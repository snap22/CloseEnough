const GRAPHQL_ENDPOINT = '/graphql';

let currentPage = 0;
let map = null;
let markersLayer = null;

function initMap() {
    map = L.map('map').setView([50, 10], 4);

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
    }).addTo(map);

    markersLayer = L.layerGroup().addTo(map);
}

function clearMarkers() {
    if (markersLayer) {
        markersLayer.clearLayers();
    }
}

function addMarkers(cities) {
    clearMarkers();

    if (cities.length === 0) return;

    const bounds = [];

    cities.forEach(city => {
        const marker = L.marker([city.latitude, city.longitude]);

        marker.bindPopup(`
            <div class="popup-title">${escapeHtml(city.name)}</div>
            <div class="popup-subtitle">${escapeHtml(city.countryName || '-')}, ${escapeHtml(continentCodeToName(city.continentName))}</div>
        `);

        marker.on('mouseover', function() {
            this.openPopup();
        });

        markersLayer.addLayer(marker);
        bounds.push([city.latitude, city.longitude]);
    });

    if (bounds.length > 0) {
        map.fitBounds(bounds, { padding: [30, 30], maxZoom: 8 });
    }
}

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
        addMarkers(result.data.getCities.content);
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
                <td colspan="3" class="empty-state">
                    <p>No cities found</p>
                </td>
            </tr>
        `;
        resultsInfo.textContent = 'No results';
        renderPagination(data);
        return;
    }

    const start = data.page * data.size + 1;
    const end = Math.min(start + data.content.length - 1, data.totalElements);
    resultsInfo.textContent = `${start}-${end} of ${data.totalElements.toLocaleString()}`;

    tbody.innerHTML = data.content.map(city => `
        <tr onclick="flyToCity(${city.latitude}, ${city.longitude}, '${escapeHtml(city.name)}')">
            <td><strong>${escapeHtml(city.name)}</strong></td>
            <td>${escapeHtml(city.countryName || '-')}</td>
            <td>${escapeHtml(continentCodeToName(city.continentName))}</td>
        </tr>
    `).join('');

    renderPagination(data);
}

function flyToCity(lat, lng, name) {
    map.flyTo([lat, lng], 10, { duration: 1 });

    markersLayer.eachLayer(marker => {
        const markerLatLng = marker.getLatLng();
        if (Math.abs(markerLatLng.lat - lat) < 0.001 && Math.abs(markerLatLng.lng - lng) < 0.001) {
            marker.openPopup();
        }
    });
}

function renderPagination(data) {
    const container = document.getElementById('pagination');
    const buttons = [];

    buttons.push(`
        <button ${data.hasPrevious ? '' : 'disabled'} onclick="searchCities(${data.page - 1})">Prev</button>
    `);

    const startPage = Math.max(0, data.page - 2);
    const endPage = Math.min(data.totalPages - 1, data.page + 2);

    if (startPage > 0) {
        buttons.push(`<button onclick="searchCities(0)">1</button>`);
        if (startPage > 1) buttons.push(`<span style="color:#666">...</span>`);
    }

    for (let i = startPage; i <= endPage; i++) {
        buttons.push(`
            <button class="${i === data.page ? 'active' : ''}" onclick="searchCities(${i})">${i + 1}</button>
        `);
    }

    if (endPage < data.totalPages - 1) {
        if (endPage < data.totalPages - 2) buttons.push(`<span style="color:#666">...</span>`);
        buttons.push(`<button onclick="searchCities(${data.totalPages - 1})">${data.totalPages}</button>`);
    }

    buttons.push(`
        <button ${data.hasNext ? '' : 'disabled'} onclick="searchCities(${data.page + 1})">Next</button>
    `);

    container.innerHTML = buttons.join('');
}

function showError(message) {
    const tbody = document.getElementById('resultsBody');
    tbody.innerHTML = `
        <tr>
            <td colspan="3" class="empty-state">
                <p style="color: #ff5757;">${escapeHtml(message)}</p>
            </td>
        </tr>
    `;
    document.getElementById('resultsInfo').textContent = '';
    document.getElementById('pagination').innerHTML = '';
    clearMarkers();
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
        'NA': 'N. America',
        'OC': 'Oceania',
        'SA': 'S. America'
    };
    return continents[code] || code || '-';
}

document.getElementById('searchBtn').addEventListener('click', () => searchCities(0));

document.querySelectorAll('#name, #startsWith, #endsWith').forEach(input => {
    input.addEventListener('keypress', (e) => {
        if (e.key === 'Enter') searchCities(0);
    });
});

initMap();
searchCities(0);
