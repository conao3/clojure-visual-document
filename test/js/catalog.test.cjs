'use strict';

const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const test = require('node:test');
const vm = require('node:vm');

const script = readFileSync('resources/public/assets/catalog.js', 'utf8');

function mount(names) {
    const items = names.map(varName => ({
        dataset: { varName, qualifiedName: 'clojure.core/' + varName },
        hidden: false
    }));
    const filter = { hidden: true };
    const input = { value: '', addEventListener(event, handler) { this[event] = handler; } };
    const status = { textContent: '' };
    const catalog = {
        querySelector(selector) {
            return {
                '.catalog-filter': filter,
                '#catalog-query': input,
                '[role="status"]': status
            }[selector];
        },
        querySelectorAll: () => items
    };

    vm.runInNewContext(script, { document: { querySelector: () => catalog } });

    return {
        filter,
        input,
        status,
        visible: () => items.filter(item => !item.hidden).map(item => item.dataset.varName),
        search(value) {
            input.value = value;
            input.input();
        }
    };
}

test('filters rendered names without fetching and restores the original list when cleared', () => {
    const page = mount(['/', 'coll?', 'map', 'mapv', '*print-length*']);
    assert.equal(page.filter.hidden, false);
    assert.equal(page.status.textContent, 'Showing 5 of 5 vars.');
    page.search('  MAP ');
    assert.deepEqual(page.visible(), ['map', 'mapv']);
    page.search('clojure.core/coll?');
    assert.deepEqual(page.visible(), ['coll?']);
    page.search('/');
    assert.deepEqual(page.visible(), ['/']);
    page.search('*print');
    assert.deepEqual(page.visible(), ['*print-length*']);
    page.search('not present');
    assert.deepEqual(page.visible(), []);
    assert.equal(page.status.textContent, 'No matching vars.');
    page.search('');
    assert.deepEqual(page.visible(), ['/', 'coll?', 'map', 'mapv', '*print-length*']);
});

test('leaves the filter hidden for an empty catalog', () => {
    const page = mount([]);
    assert.equal(page.filter.hidden, true);
    assert.equal(page.input.input, undefined);
});
