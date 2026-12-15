(() => {
    const byId = id => document.getElementById(id);
    const root = byId('analytics');
    if (!root) return;
    const api = root.dataset.api;
    const pageSize = 50;
    let reports = [];
    let reportOffset = 0;
    let eventOffset = 0;
    let selection;
    let appliedKind;
    let appliedFilters;
    let revision = 0;

    function displayDate(value) {
        return value == null ? '—' : new Date(value).toLocaleString();
    }

    async function read(path) {
        const response = await fetch(api + path);
        if (!response.ok) {
            const error = await response.json().catch(() => ({}));
            throw new Error(error.error || `Request failed (${response.status})`);
        }
        return response.json();
    }

    function showError(error) {
        byId('analytics-error').textContent = error.message;
        byId('analytics-error').hidden = false;
    }

    async function storage() {
        const label = byId('storage');
        const light = byId('storage-light');
        const detail = byId('storage-detail');
        try {
            const health = await read('/health');
            const state = health.connectionStatus;
            light.dataset.state = state;
            const status = state === 'connected' ? 'Connected'
                : state === 'disconnected' ? 'Connection failed' : 'Checking connection';
            label.textContent = `MongoDB · ${status}${health.database ? ' · ' + health.database : ''}`;

            const messages = [];
            if (health.pending > 0) messages.push(`${health.pending} pending events`);
            if (health.journalError) messages.push('Local journal write failed');
            if (health.storageError && state === 'connected') messages.push('Analytics writes are failing and will retry');
            detail.textContent = messages.join(' · ');
            detail.hidden = !messages.length;
        } catch {
            light.dataset.state = 'disconnected';
            label.textContent = 'MongoDB · Status unavailable';
            detail.hidden = true;
        }
    }

    function chart() {
        const host = byId('chart');
        host.replaceChildren();
        const key = byId('metric').value;
        const values = reports.filter(report => Number.isFinite(report[key]));
        if (!values.length) {
            host.textContent = 'No values for this measurement on this page.';
            return;
        }
        const max = Math.max(1, ...values.map(report => Math.abs(report[key])));
        for (const report of values) {
            const button = document.createElement('button');
            button.className = 'analytics-bar';
            button.type = 'button';
            button.textContent = `${displayDate(report.startedAt)} · ${report[key]}`;
            const bar = document.createElement('span');
            bar.style.width = `${Math.abs(report[key]) / max * 100}%`;
            button.append(bar);
            button.onclick = () => inspect(report).catch(showError);
            host.append(button);
        }
    }

    async function loadReports() {
        const version = ++revision;
        byId('analytics-error').hidden = true;
        byId('previous').disabled = true;
        byId('next').disabled = true;
        const query = new URLSearchParams(appliedFilters);
        query.set('offset', reportOffset);
        const result = await read(`/${appliedKind}?${query}`);
        if (version !== revision) return;
        reports = result;
        const rows = byId('report-rows');
        rows.replaceChildren();
        chart();
        for (const report of reports) {
            const row = rows.insertRow();
            for (const value of [displayDate(report.startedAt), report.status, report.solvingTimeMs, report.solvingSteps]) {
                row.insertCell().textContent = value ?? '—';
            }
            const button = document.createElement('button');
            button.className = 'btn btn-sm btn-outline-primary';
            button.textContent = 'Inspect';
            button.onclick = () => inspect(report).catch(showError);
            row.insertCell().append(button);
        }
        byId('report-count').textContent = reports.length
            ? `Showing ${reportOffset + 1}–${reportOffset + reports.length}` : 'No reports on this page.';
        byId('previous').disabled = reportOffset === 0;
        byId('next').disabled = reports.length < pageSize;
    }

    async function inspect(report) {
        selection = {path: `/${appliedKind}/${encodeURIComponent(report._id)}`};
        eventOffset = 0;
        byId('selection').textContent = `${report.status} · ${displayDate(report.startedAt)} · ${report._id}`;
        byId('summary').textContent = JSON.stringify(report, null, 2);
        byId('events').replaceChildren();
        byId('events-export').href = api + selection.path + '/events.csv';
        byId('json-export').href = api + selection.path + '/export.json';
        byId('details').hidden = false;
        await loadEvents();
    }

    async function loadEvents() {
        const current = selection;
        if (!current) return;
        const more = byId('more');
        more.disabled = true;
        try {
            const events = await read(`${current.path}/events?offset=${eventOffset}`);
            if (current !== selection) return;
            eventOffset += events.length;
            more.hidden = events.length < pageSize;
            for (const event of events) {
                const details = document.createElement('details');
                details.className = 'analytics-event';
                const title = document.createElement('summary');
                title.textContent = `${displayDate(event.timestamp)} · ${event.type}`;
                const payload = document.createElement('pre');
                payload.className = 'plan-json-output';
                payload.tabIndex = 0;
                details.append(title, payload);
                details.ontoggle = async () => {
                    if (!details.open || payload.dataset.loaded) return;
                    payload.textContent = 'Loading…';
                    try {
                        const data = await read(`/events/${encodeURIComponent(event._id)}/payload`);
                        payload.textContent = JSON.stringify(data.payload, null, 2);
                        payload.dataset.loaded = 'true';
                    } catch (error) { payload.textContent = error.message; }
                };
                byId('events').append(details);
            }
        } finally {
            if (current === selection) more.disabled = false;
        }
    }

    function refresh() {
        appliedKind = byId('kind').value;
        appliedFilters = new URLSearchParams();
        const status = byId('status-filter').value.trim();
        if (status) appliedFilters.set('status', status.toUpperCase());
        for (const key of ['from', 'to']) {
            if (byId(key).value) appliedFilters.set(key, new Date(byId(key).value).toISOString());
        }
        byId('reports-export').href = `${api}/${appliedKind}/export.csv?${appliedFilters}`;
        reportOffset = 0;
        selection = null;
        reports = [];
        byId('report-rows').replaceChildren();
        chart();
        byId('details').hidden = true;
        byId('selection').textContent = 'Select a report to inspect its inputs, measurements and events.';
        loadReports().catch(showError);
    }

    byId('filters').onsubmit = event => { event.preventDefault(); refresh(); };
    byId('kind').onchange = refresh;
    byId('metric').onchange = chart;
    byId('previous').onclick = () => { reportOffset -= pageSize; loadReports().catch(showError); };
    byId('next').onclick = () => { reportOffset += pageSize; loadReports().catch(showError); };
    byId('more').onclick = () => loadEvents().catch(showError);
    refresh();
    async function pollStorage() {
        await storage();
        setTimeout(pollStorage, 5000);
    }
    pollStorage();
})();
