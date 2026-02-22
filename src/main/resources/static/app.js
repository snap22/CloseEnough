const GRAPHQL_ENDPOINT = '/graphql';

let currentPage = 0;

async function searchCities(page = 0) {
    const name = document.getElementById('name').value.trim();
    const startsWith = document.getElementById('startsWith').value.trim();
    const endsWith = document.getElementById('endsWith').value.trim();
    const continentsSelect = document.getElementById('continents');
    const continents = Array.from(continentsSelect.selectedOptions).map(opt => opt.value);
    const maxDistance = parseInt(document.getElementById('maxDistance').value) || 3;
    const pageSize = parseInt(document.getElementById('pageSize').value) || 20;

    currentPage = page;

    const filter = {
        page: page,
        size: pageSize,
        maxLevenshteinDistance: maxDistance
    };

    if (name) filter.name = name;
    if (startsWith) filter.startsWith = startsWith;
    if (endsWith) filter.endsWith = endsWith;
    if (continents.length > 0) filter.continents = continents;

    const query = `
        query GetCities($filter: CityFilterInput) {
            getCities(filter: $filter) {
                content {
                    id
                    name
                    countryName
                    continentName
                    latitude
                    longitude
                    difference
                }
                page
                size
                totalElements
                totalPages
                hasNext
                hasPrevious
            }
        }
    `;

    try {
        const response = await fetch(GRAPHQL_ENDPOINT, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify({
                query: query,
                variables: { filter: filter }
            })
        });

        const result = await response.json();

        if (result.errors) {
            console.error('GraphQL errors:', result.errors);
            showError('An error occurred while searching');
            return;
        }

        renderResults(result.data.getCities);
    } catch (error) {
        console.error('Fetch error:', error);
        showError('Failed to connect to the server');
    }
}

function renderResults(data) {
    const tbody = document.getElementById('resultsBody');
    const resultsInfo = document.getElementById('resultsInfo');

    if (data.content.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="6" class="empty-state">
                    <p>No cities found. Try adjusting your search criteria.</p>
                </td>
            </tr>
        `;
        resultsInfo.textContent = 'No results';
        renderPagination(data, 'pagination');
        renderPagination(data, 'paginationBottom');
        return;
    }

    const start = data.page * data.size + 1;
    const end = Math.min(start + data.content.length - 1, data.totalElements);
    resultsInfo.textContent = `Showing ${start}-${end} of ${data.totalElements.toLocaleString()} results`;

    tbody.innerHTML = data.content.map(city => `
        <tr>
            <td><strong>${escapeHtml(city.name)}</strong></td>
            <td>${escapeHtml(city.countryName || '-')}</td>
            <td>${escapeHtml(continentCodeToName(city.continentName))}</td>
            <td>${city.latitude.toFixed(4)}</td>
            <td>${city.longitude.toFixed(4)}</td>
            <td><span class="distance-badge distance-${Math.min(city.difference, 3)}">${city.difference}</span></td>
        </tr>
    `).join('');

    renderPagination(data, 'pagination');
    renderPagination(data, 'paginationBottom');
}

function renderPagination(data, containerId) {
    const container = document.getElementById(containerId);
    const buttons = [];

    buttons.push(`
        <button ${data.hasPrevious ? '' : 'disabled'} onclick="searchCities(0)">First</button>
        <button ${data.hasPrevious ? '' : 'disabled'} onclick="searchCities(${data.page - 1})">Prev</button>
    `);

    const startPage = Math.max(0, data.page - 2);
    const endPage = Math.min(data.totalPages - 1, data.page + 2);

    for (let i = startPage; i <= endPage; i++) {
        buttons.push(`
            <button class="${i === data.page ? 'active' : ''}" onclick="searchCities(${i})">${i + 1}</button>
        `);
    }

    buttons.push(`
        <button ${data.hasNext ? '' : 'disabled'} onclick="searchCities(${data.page + 1})">Next</button>
        <button ${data.hasNext ? '' : 'disabled'} onclick="searchCities(${data.totalPages - 1})">Last</button>
    `);

    container.innerHTML = buttons.join('');
}

function showError(message) {
    const tbody = document.getElementById('resultsBody');
    tbody.innerHTML = `
        <tr>
            <td colspan="6" class="empty-state">
                <p style="color: #ff5757;">${escapeHtml(message)}</p>
            </td>
        </tr>
    `;
    document.getElementById('resultsInfo').textContent = '';
    document.getElementById('pagination').innerHTML = '';
    document.getElementById('paginationBottom').innerHTML = '';
}

function escapeHtml(text) {
    if (!text) return '';
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

function continentCodeToName(code) {
    const continents = {
        'AF': 'Africa',
        'AN': 'Antarctica',
        'AS': 'Asia',
        'EU': 'Europe',
        'NA': 'North America',
        'OC': 'Oceania',
        'SA': 'South America'
    };
    return continents[code] || code || '-';
}

document.getElementById('searchBtn').addEventListener('click', () => searchCities(0));

document.querySelectorAll('#name, #startsWith, #endsWith').forEach(input => {
    input.addEventListener('keypress', (e) => {
        if (e.key === 'Enter') searchCities(0);
    });
});

searchCities(0);
