const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const code = fs.readFileSync(require('node:path').join(__dirname, '../../main/resources/static/js/application.js'), 'utf8');
function mount(document) {
    let click;
    document.addEventListener = (name, handler) => { assert.equal(name, 'click'); click = handler; };
    // Monaco's AMD loader must not intercept this script.
    vm.runInNewContext(code, {document, define() { throw new Error('AMD dependency'); }});
    return click;
}
test('dismiss removes only the chosen notification and restores keyboard focus', () => {
    let removed = 0, focused = 0, prevented = 0;
    const heading = {tagName: 'H1', focus() { focused++; }};
    const alert = {contains: () => true, parentElement: {querySelector: () => null}, remove() { removed++; }};
    const close = {closest: () => alert};
    const click = mount({activeElement: close, querySelector: () => heading});
    click({target: {closest: selector => selector.includes('dismiss') ? close : null}, preventDefault() { prevented++; }});
    assert.equal(removed, 1); assert.equal(prevented, 1); assert.equal(focused, 1); assert.equal(heading.tabIndex, -1);
});
test('dismiss focuses the next notification without moving focus for pointer-only dismissal', () => {
    let focused = 0;
    const alert = {contains: () => true, parentElement: {querySelector: () => ({focus() { focused++; }})}, remove() {}};
    const click = mount({querySelector: () => null});
    const event = {target: {closest: () => ({closest: () => alert})}, preventDefault() {}};
    click(event); assert.equal(focused, 1);
    alert.contains = () => false;
    click(event); assert.equal(focused, 1);
});
test('mobile navigation toggles visibility and accessible expanded state', () => {
    let shown = false, expanded;
    const toggle = {getAttribute: () => 'navbarNav', setAttribute(name, value) { assert.equal(name, 'aria-expanded'); expanded = value; }};
    const click = mount({getElementById: () => ({classList: {toggle() { shown = !shown; return shown; }}})});
    const event = {target: {closest: selector => selector.includes('navigation') ? toggle : null}, preventDefault() {}};
    click(event); assert.equal(shown, true); assert.equal(expanded, 'true');
    click(event); assert.equal(shown, false); assert.equal(expanded, 'false');
});
