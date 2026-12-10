const {test} = require('node:test');
const assert = require('node:assert/strict');
const {feedbackRequest} = require('../../main/resources/static/js/acting-monitor.js');
test('feedback uses server dispatch sequence and does not round token IDs', () => {
    assert.deepEqual(feedbackRequest({sequence: 5, tokenId: '9223372036854775807'}, 2), {sequence: 5, code: 2});
});
test('rejects missing dispatch, invalid result and unsafe sequence', () => {
    for (const [pending, code] of [[null, 0], [{sequence: 1}, 3], [{sequence: 1}, NaN], [{sequence: 1e30}, 0]]) {
        assert.throws(() => feedbackRequest(pending, code));
    }
});
const {prettyPayload, commandDescription, newestFirst, compactPlan} = require('../../main/resources/static/js/acting-monitor.js');
test('formats received JSON without rounding command IDs or altering string content', () => {
    const raw = '{"tokenId":9223372036854775807,"token":{"parameters":["a, b", "quote\\\"test"]}}';
    const formatted = prettyPayload(raw);
    assert.match(formatted, /9223372036854775807/);
    assert.match(formatted, /\n/);
    assert.deepEqual(JSON.parse(formatted), JSON.parse(raw));
    assert.equal(prettyPayload('not JSON'), 'not JSON');
});
test('messages are newest first and command summaries include operation and target', () => {
    const messages = [{sequence: 1}, {sequence: 3}, {sequence: 2}];
    assert.deepEqual(newestFirst(messages).map(m => m.sequence), [3, 2, 1]);
    assert.equal(messages[0].sequence, 1);
    assert.equal(commandDescription({payload:'{"token":{"component":"UGV","predicate":"navigate","parameters":["A"]}}'}), 'UGV · navigate (A)');
    assert.equal(commandDescription({payload:'bad'}), 'Command details unavailable');
});
test('compact execution plan uses lower start/duration bounds and separates overlap', () => {
    const plan = {timelines: [{name:'robot', tokens:[
        {id:1, signature:'move', start:[5,9], duration:[10,20]},
        {id:2, signature:'inspect', start:[10,15], duration:[2,8]},
        {id:3, signature:'idle', start:[15,20], duration:[0,1]},
        {id:4, start:[NaN], duration:[5]}
    ]}]};
    const result = compactPlan(plan);
    assert.equal(result.min, 0); assert.equal(result.max, 15);
    assert.equal(result.rows[0].levels, 2);
    assert.equal(result.rows[0].tokens.length, 3);
    assert.equal(result.rows[0].tokens[0].to, 15);
    assert.equal(result.rows[0].tokens[1].level, 1);
    assert.equal(result.rows[0].tokens[2].level, 0);
    assert.deepEqual(compactPlan(null).rows, []);
});
const {agentStateDescription, observedFeedback} = require('../../main/resources/static/js/acting-monitor.js');
test('agent state and observed feedback do not infer plan completion', () => {
    assert.match(agentStateDescription('EXECUTING'), /Executing/);
    const goal = {executionStartedAt:'2026-12-09T10:00:00Z'};
    const dispatches = [{sequence:10, tokenId:'1', receivedAt:'2026-12-09T10:00:01Z'}, {sequence:9, tokenId:'2', receivedAt:'2026-12-09T09:00:00Z'}];
    const feedbacks = [{commandSequence:10, tokenId:'1', payload:'{"code":0}'}];
    assert.match(observedFeedback(goal,dispatches,feedbacks), /1 dispatched · 1 with feedback · 0 awaiting/);
    assert.doesNotMatch(observedFeedback(goal,dispatches,feedbacks), /completed/i);
});
