'use strict';

const catalog = document.querySelector('[data-catalog]');
const filter = catalog.querySelector('.catalog-filter');
const queryInput = catalog.querySelector('#catalog-query');
const status = catalog.querySelector('[role="status"]');
const vars = Array.from(catalog.querySelectorAll('[data-var-name]'));

function updateResults() {
    const query = queryInput.value.trim().toLowerCase();
    const key = query.includes('/') && query !== '/' ? 'qualifiedName' : 'varName';
    let count = 0;
    for (const item of vars) {
        item.hidden = !item.dataset[key].toLowerCase().includes(query);
        count += Number(!item.hidden);
    }
    status.textContent = count === 0
        ? 'No matching vars.'
        : `Showing ${count} of ${vars.length} vars.`;
}

if (vars.length > 0) {
    queryInput.addEventListener('input', updateResults);
    updateResults();
    filter.hidden = false;
}
