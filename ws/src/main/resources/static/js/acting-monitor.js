/* Server-side MQTT subscriptions keep broker credentials out of the browser. */
function feedbackRequest(pending, code) {
    if (!pending || !Number.isSafeInteger(pending.sequence) || ![0, 1, 2].includes(code)) throw new Error('No valid pending command');
    return {sequence: pending.sequence, code};
}
function parsePayload(message) {
    try { return JSON.parse(message.payload); } catch { return null; }
}
// Format JSON without converting integer lexemes (command IDs may exceed JS precision).
function prettyPayload(raw) {
    try { JSON.parse(raw); } catch { return raw; }
    let output = '', depth = 0, quoted = false, escaped = false;
    for (const char of raw) {
        if (quoted) {
            output += char;
            if (escaped) escaped = false;
            else if (char === '\\') escaped = true;
            else if (char === '"') quoted = false;
        } else if (char === '"') { quoted = true; output += char; }
        else if (char === '{' || char === '[') { depth++; if (depth > 40) return raw; output += char + '\n' + '  '.repeat(depth); }
        else if (char === '}' || char === ']') { depth--; output = output.trimEnd() + '\n' + '  '.repeat(depth) + char; }
        else if (char === ',') output += ',\n' + '  '.repeat(depth);
        else if (char === ':') output += ': ';
        else if (!/\s/.test(char)) output += char;
    }
    return output;
}
function commandDescription(message) {
    const data = parsePayload(message);
    const token = data?.token;
    if (!token || typeof token !== 'object') return 'Command details unavailable';
    const parameters = Array.isArray(token.parameters) ? token.parameters.map(String).join(', ') : '';
    return `${token.component || 'Unknown component'} · ${token.predicate || token.signature || 'Command'}${parameters ? ` (${parameters})` : ''}`;
}
function newestFirst(messages) { return [...messages].sort((a, b) => b.sequence - a.sequence); }
function compactPlan(plan) {
    const rows = [];
    for (const timeline of plan?.timelines || []) {
        const tokens = [];
        for (const token of timeline.tokens || []) {
            const start = token.start?.[0], duration = token.duration?.[0];
            if (!Number.isFinite(start) || !Number.isFinite(duration) || duration < 0 || !Number.isFinite(start + duration)) continue;
            tokens.push({...token, from: start, to: start + duration});
        }
        tokens.sort((a, b) => a.from - b.from);
        // Assign overlapping activities to separate small rows within their timeline.
        const ends = [];
        for (const token of tokens) {
            let level = ends.findIndex(end => end <= token.from);
            if (level < 0) level = ends.length;
            ends[level] = token.to;
            token.level = level;
        }
        if (tokens.length) rows.push({name: timeline.name, tokens, levels: ends.length});
    }
    let min = 0, max = 0;
    for (const row of rows) for (const token of row.tokens) { min = Math.min(min, token.from); max = Math.max(max, token.to); }
    return {rows, min, max: max > min ? max : min + 1};
}
function agentStateDescription(state) {
    return ({OFFLINE:'Agent stopped. Select a model, then Setup and Start.', READY:'Ready to accept a goal.', RUNNING:'Agent running; awaiting or selecting work.',
        STARTING:'Starting agent processes…', INITIALIZING:'Loading the domain and execution platform…', DELIBERATING:'Planning a solution for the goal…',
        PREPARING_EXECUTION:'Preparing the plan for execution…', EXECUTING:'Executing the active plan and waiting for command results.',
        SUSPENDED:'Execution suspended; recovery may be required.', STOPPING:'Stopping execution…', CLEARNING:'Clearing the agent state…'})[state] || 'Checking agent state…';
}
function observedFeedback(goal, dispatches, feedbacks) {
    if (!goal) return '';
    const start = Date.parse(goal.executionStartedAt), end = goal.executionEndedAt ? Date.parse(goal.executionEndedAt) : Infinity;
    const ids = new Set(dispatches.filter(m => !m.retained && m.tokenId && Date.parse(m.receivedAt) >= start && Date.parse(m.receivedAt) <= end).map(m => m.sequence));
    const answered = new Set(feedbacks.filter(m => !m.retained && ids.has(m.commandSequence) && [0,1,2].includes(parsePayload(m)?.code)).map(m => m.commandSequence));
    return ids.size ? `Observed on MQTT: ${ids.size} dispatched · ${answered.size} with feedback · ${ids.size - answered.size} awaiting feedback. (Recent monitor history.)` : 'No dispatches observed for this execution in the recent monitor history.';
}
if (typeof module !== 'undefined') module.exports = {feedbackRequest, prettyPayload, commandDescription, newestFirst, compactPlan, agentStateDescription, observedFeedback};
if (typeof document !== 'undefined') document.addEventListener('DOMContentLoaded', () => {
    const root = document.getElementById('acting-dashboard');
    const byId = id => document.getElementById(id);
    const node = (tag, text, className) => {
        const result = document.createElement(tag);
        if (text !== undefined) result.textContent = text;
        if (className) result.className = className;
        return result;
    };
    const time = value => new Date(value).toLocaleTimeString();
    let pending = null, connected = false, sending = false, stopped = false, sendingTarget = null;
    const signatures = {};
    let historyRevision = 0;
    function updateSend() {
        const code = Number(byId('feedback-code').value);
        const target = sending ? sendingTarget : pending;
        byId('send-feedback').disabled = sending || !connected || !pending;
        byId('feedback-code').disabled = sending;
        byId('send-feedback').textContent = sending ? 'Publishing…' : `Send ${['success', 'failure', 'interrupted'][code]} feedback`;
        const description = byId('feedback-target');
        description.replaceChildren();
        if (target) {
            description.append(node('strong', commandDescription(target)), node('small', `Command ID: ${target.tokenId}`), node('small', `Dispatched ${time(target.receivedAt)} · awaiting result`));
        } else description.textContent = connected ? 'No unanswered command available for feedback.' : 'Waiting for a live MQTT connection.';
        byId('feedback-preview').textContent = target ? `{"tokenId":${target.tokenId},"code":${code}}` : '';
    }
    function history(id, messages) {
        messages = newestFirst(messages);
        const isFeedback = id === 'feedback-messages';
        const signature = JSON.stringify(messages);
        if (signatures[id] === signature) return;
        signatures[id] = signature;
        byId(isFeedback ? 'feedback-count' : 'dispatch-count').textContent = messages.length;
        const host = byId(id);
        const oldScroll = host.scrollTop, oldHeight = host.scrollHeight;
        const expanded = new Map([...host.querySelectorAll('details')].map(item => [item.dataset.sequence, item.open]));
        host.replaceChildren();
        if (!messages.length) host.append(node('p', 'Waiting for messages on this topic…', 'small text-secondary p-2'));
        messages.forEach((message, index) => {
            const data = parsePayload(message);
            const matched = isFeedback && message.commandPayload ? {payload: message.commandPayload, tokenId: message.tokenId} : null;
            const item = node('details', undefined, `message-card${index === 0 ? ' is-latest' : ''}`);
            item.dataset.sequence = String(message.sequence);
            const summary = node('summary');
            const meta = node('span', undefined, 'message-meta');
            if (index === 0) meta.append(node('span', 'LATEST', `badge ${isFeedback ? 'text-bg-success' : 'text-bg-primary'}`));
            meta.append(node('time', time(message.receivedAt)));
            meta.title = new Date(message.receivedAt).toLocaleString();
            if (message.retained) meta.append(node('span', 'RETAINED', 'badge text-bg-secondary'));
            if (message.truncated) meta.append(node('span', 'TRUNCATED', 'badge text-bg-secondary'));
            const outcome = Number.isInteger(data?.code) ? ['Success', 'Failure', 'Interrupted'][data.code] : null;
            const title = isFeedback ? (outcome || 'Feedback received') : commandDescription(message);
            summary.append(meta, node('strong', title, 'message-title'));
            if (isFeedback && outcome) summary.lastChild.classList.add(['text-success', 'text-danger', 'text-warning'][data.code]);
            if (matched) summary.append(node('span', commandDescription(matched), 'message-subtitle'));
            summary.append(node('span', message.tokenId ? `Command ID: ${message.tokenId}` : 'No correlated command ID', 'message-subtitle'));
            item.append(summary, node('pre', prettyPayload(message.payload), 'monitor-json'));
            item.open = expanded.has(String(message.sequence)) ? expanded.get(String(message.sequence)) : index === 0;
            host.append(item);
        });
        host.scrollTop = oldScroll < 12 ? 0 : oldScroll + Math.max(0, host.scrollHeight - oldHeight);
    }
    function renderGoal(goal, status) {
        const outcome = goal?.outcome;
        byId('execution-outcome').textContent = outcome === 'COMPLETED' ? 'Completed successfully' : outcome || (goal ? 'In progress' : 'Waiting');
        byId('execution-outcome').className = 'badge ' + (outcome === 'COMPLETED' ? 'text-bg-success' : outcome ? 'text-bg-warning' : 'text-bg-primary');
        byId('current-goal-status').textContent = goal ? (outcome ? `Last execution · goal ${goal.id} · ended ${new Date(goal.executionEndedAt).toLocaleString()}` : `Goal ${goal.id} · ${status} · started ${time(goal.executionStartedAt)}`) : `No goal in execution · ${status}`;
        if (outcome === 'COMPLETED') byId('current-goal-status').textContent += ' · Executive confirms the plan finished.';
        const signature = JSON.stringify(goal);
        if (signatures.goal === signature) return;
        signatures.goal = signature;
        const summary = byId('goal-summary'), chart = byId('execution-plan');
        summary.replaceChildren(); chart.replaceChildren();
        byId('goal-json-details').hidden = !goal;
        byId('current-goal').textContent = '';
        if (!goal) { summary.append(node('p', 'The active goal and its plan appear here when the executive starts processing them.', 'small text-secondary mb-0')); return; }
        for (const token of goal.goals || []) {
            summary.append(node('div', `${token.component} · ${token.predicate} (${(token.parameters || []).join(', ')})`, 'goal-token'));
        }
        const {plan, planError, ...specification} = goal;
        byId('current-goal').textContent = JSON.stringify(specification, null, 2);
        const projected = compactPlan(plan);
        if (!projected.rows.length) { chart.append(node('p', planError || 'No execution plan available for this goal yet.', 'plan-caption')); return; }
        chart.append(node('h3', 'Execution plan', 'h6'), node('p', `Scheduled projection · model time ${projected.min}–${projected.max}. Earliest start + minimum duration; bars do not indicate completion.`, 'plan-caption'));
        const lanes = node('div', undefined, 'plan-chart');
        for (const row of projected.rows) {
            const lane = node('div', undefined, 'plan-lane');
            lane.append(node('div', row.name, 'plan-lane-label'));
            const track = node('div', undefined, 'plan-track');
            track.style.height = `${row.levels * 28}px`;
            for (const token of row.tokens) {
                const bar = node('div', token.signature || String(token.id), 'plan-token');
                bar.style.left = `${100 * (token.from - projected.min) / (projected.max - projected.min)}%`;
                bar.style.width = `${100 * (token.to - token.from) / (projected.max - projected.min)}%`;
                bar.style.top = `${token.level * 28}px`;
                const description = `${row.name}: ${token.signature || token.id}. Start [${token.start}], duration [${token.duration}], end [${token.end || ''}].`;
                bar.title = description; bar.tabIndex = 0; bar.setAttribute('aria-label', description);
                bar.onfocus = bar.onclick = () => { detail.textContent = description; };
                track.append(bar);
            }
            lane.append(track); lanes.append(lane);
        }
        const detail = node('p', 'Select a token to inspect its temporal bounds.', 'plan-caption mt-2');
        chart.append(lanes, detail);
    }
    async function readResponse(response) {
        const data = await response.json();
        if (!response.ok) throw new Error(data.detail || data.message || `HTTP ${response.status}`);
        return data;
    }
    async function poll() {
        const revision = historyRevision;
        try {
            const data = await readResponse(await fetch(root.dataset.monitorUrl, {signal: AbortSignal.timeout(8000), cache: 'no-store'}));
            if (revision !== historyRevision) return;
            connected = data.connected;
            pending = data.publishing || data.agentStatus !== 'EXECUTING' ? null : data.pending;
            byId('monitor-status').textContent = connected ? '● MQTT connected · live topics' : (data.error || 'Connecting to MQTT…');
            byId('monitor-status').className = connected ? 'small text-success fw-semibold' : 'small text-warning fw-semibold';
            byId('agent-status').textContent = data.agentStatus;
            byId('agent-state-card').dataset.state = data.agentStatus;
            byId('agent-state-detail').textContent = agentStateDescription(data.agentStatus);
            byId('broker-address').textContent = `${data.brokerHost || 'Unavailable'}${data.brokerPort > 0 ? ':' + data.brokerPort : ''}${data.brokerTransport ? ' (' + data.brokerTransport + ')' : ''}`;
            const filename = path => path ? path.split(/[\/]/).pop() : 'None';
            const model = data.model || {};
            byId('acting-model-info').textContent = `Selected: ${filename(model.selected)}\nLoaded by agent: ${filename(model.loaded)}\n${model.requiresSetup ? 'Setup required to load the selected domain.' : 'Agent uses the selected domain snapshot.'}`;
            byId('acting-model-info').title = `Selected: ${model.selected || 'None'}\nLoaded: ${model.loaded || 'None'}`;
            byId('dispatch-topic').textContent = data.dispatchTopic;
            byId('feedback-topic').textContent = data.feedbackTopic;
            const execution = data.currentGoal || data.lastExecution;
            renderGoal(execution, data.agentStatus);
            byId('execution-feedback-summary').textContent = observedFeedback(execution, data.dispatches, data.feedbacks);
            history('dispatch-messages', data.dispatches);
            history('feedback-messages', data.feedbacks);
        } catch (error) {
            connected = false; pending = null;
            byId('monitor-status').textContent = `Monitor unavailable: ${error.message}. Retrying…`;
            byId('monitor-status').className = 'small text-danger';
            byId('agent-status').textContent = 'UNKNOWN';
            byId('agent-state-card').dataset.state = 'UNKNOWN';
            byId('agent-state-detail').textContent = 'Connection lost. Status and execution information may be stale.';
            byId('current-goal-status').textContent = 'Connection lost — goal and plan below may be stale.';
        } finally {
            updateSend();
            if (!stopped) setTimeout(poll, 1500);
        }
    }
    for (const button of root.querySelectorAll('[data-clear-feed]')) {
        button.onclick = async () => {
            const feed = button.dataset.clearFeed;
            const label = feed === 'dispatches' ? 'Dispatch' : 'Feedback';
            button.disabled = true;
            try {
                const response = await fetch(`${root.dataset.monitorUrl}/history/${feed}`, {
                    method: 'DELETE', signal: AbortSignal.timeout(8000)
                });
                if (!response.ok) await readResponse(response);
                historyRevision++;
                history(feed === 'dispatches' ? 'dispatch-messages' : 'feedback-messages', []);
                byId('history-result').textContent = `${label} history cleared.`;
            } catch (error) {
                byId('history-result').textContent = `Could not clear ${label.toLowerCase()} history: ${error.message}`;
            } finally { button.disabled = false; }
        };
    }
    byId('feedback-code').onchange = updateSend;
    byId('send-feedback').onclick = async () => {
        if (sending || !connected || !pending) return;
        const target = pending;
        const request = feedbackRequest(target, Number(byId('feedback-code').value));
        sendingTarget = target; sending = true; updateSend();
        byId('feedback-result').textContent = `Publishing feedback for command ${target.tokenId}…`;
        try {
            const result = await readResponse(await fetch(root.dataset.feedbackUrl, {
                method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify(request), signal: AbortSignal.timeout(10000)
            }));
            byId('feedback-result').textContent = `Command ${target.tokenId}: ${result.message}`;
        } catch (error) {
            byId('feedback-result').textContent = `Command ${target.tokenId}: feedback not confirmed. ${error.message}. Check received feedback before trying again.`;
        } finally { pending = null; sending = false; sendingTarget = null; updateSend(); }
    };
    window.addEventListener('pagehide', () => { stopped = true; });
    poll();
});
