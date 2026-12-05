// Dashboard Temps Reel : Chart.js + WebSocket STOMP (/ws-meteo -> /topic/mesures)
document.addEventListener('DOMContentLoaded', () => {
    const MAX_POINTS = 30;
    const sensorFilter = document.getElementById('sensorFilter');
    const wsBadge = document.getElementById('wsStatusBadge');
    const cardsContainer = document.getElementById('sensorCardsContainer');

    const tempCtx = document.getElementById('temperatureChart').getContext('2d');
    const humCtx = document.getElementById('humidityChart').getContext('2d');

    const tempChart = new Chart(tempCtx, {
        type: 'line',
        data: {
            labels: [],
            datasets: [{
                label: 'Température (°C)',
                data: [],
                borderColor: '#dc2626',
                backgroundColor: 'rgba(220, 38, 38, 0.12)',
                borderWidth: 2,
                tension: 0.3,
                fill: true,
                pointRadius: 3
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            animation: false,
            scales: {
                y: {
                    title: {display: true, text: '°C'}
                }
            }
        }
    });

    const humChart = new Chart(humCtx, {
        type: 'line',
        data: {
            labels: [],
            datasets: [{
                label: 'Humidité (%)',
                data: [],
                borderColor: '#1d5fa7',
                backgroundColor: 'rgba(29, 95, 167, 0.12)',
                borderWidth: 2,
                tension: 0.3,
                fill: true,
                pointRadius: 3
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            animation: false,
            scales: {
                y: {
                    min: 0,
                    max: 100,
                    title: {display: true, text: '%'}
                }
            }
        }
    });

    function escapeHtml(str) {
        return String(str ?? '')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;');
    }

    function pushPointToCharts(item) {
        const label = `${item.horodatage} (${item.sensorId})`;
        tempChart.data.labels.push(label);
        tempChart.data.datasets[0].data.push(item.temperature);
        humChart.data.labels.push(label);
        humChart.data.datasets[0].data.push(item.humidite);

        if (tempChart.data.labels.length > MAX_POINTS) {
            tempChart.data.labels.shift();
            tempChart.data.datasets[0].data.shift();
        }
        if (humChart.data.labels.length > MAX_POINTS) {
            humChart.data.labels.shift();
            humChart.data.datasets[0].data.shift();
        }
        tempChart.update('none');
        humChart.update('none');
    }

    function updateSummaryCards(item) {
        document.getElementById('statTotalCapteurs').textContent = item.totalCapteurs;
        document.getElementById('statCapteursActifs').textContent = item.capteursActifs;
        document.getElementById('statLatestTemp').textContent = `${Number(item.temperature).toFixed(1)} °C`;
        document.getElementById('statLatestTempSensor').textContent = `${item.sensorId} (${item.emplacement})`;
        document.getElementById('statLatestHum').textContent = `${Number(item.humidite).toFixed(1)} %`;
        document.getElementById('statLatestTime').textContent = item.horodatage;

        let card = cardsContainer.querySelector(`[data-sensor-card="${CSS.escape(item.sensorId)}"]`);
        if (!card) {
            const col = document.createElement('div');
            col.className = 'col-md-4';
            col.setAttribute('data-sensor-card', item.sensorId);
            col.innerHTML = `
                <div class="card card-meteo p-3">
                    <div class="d-flex justify-content-between align-items-start">
                        <div>
                            <span class="badge bg-dark font-monospace">${escapeHtml(item.sensorId)}</span>
                            <span class="fw-semibold ms-1">${escapeHtml(item.sensorName)}</span>
                            <div class="small text-muted">${escapeHtml(item.emplacement)}</div>
                        </div>
                        <small class="text-muted font-monospace js-card-time"></small>
                    </div>
                    <div class="d-flex gap-4 mt-3">
                        <div>
                            <div class="small text-muted">Température</div>
                            <div class="fs-5 fw-bold text-danger js-card-temp"></div>
                        </div>
                        <div>
                            <div class="small text-muted">Humidité</div>
                            <div class="fs-5 fw-bold text-primary js-card-hum"></div>
                        </div>
                    </div>
                </div>`;
            cardsContainer.appendChild(col);
            card = col;
        }
        card.querySelector('.js-card-time').textContent = item.horodatage;
        card.querySelector('.js-card-temp').textContent = `${Number(item.temperature).toFixed(1)} °C`;
        card.querySelector('.js-card-hum').textContent = `${Number(item.humidite).toFixed(1)} %`;
    }

    async function loadInitialHistory(capteurId) {
        const url = capteurId
            ? `/api/dashboard/historique?capteurId=${encodeURIComponent(capteurId)}`
            : '/api/dashboard/historique';
        try {
            const response = await fetch(url, {cache: 'no-store'});
            if (!response.ok) return;
            const payload = await response.json();

            tempChart.data.labels = [];
            tempChart.data.datasets[0].data = [];
            humChart.data.labels = [];
            humChart.data.datasets[0].data = [];

            payload.series.forEach(item => pushPointToCharts(item));
            tempChart.update('none');
            humChart.update('none');
        } catch (err) {
            console.error('Erreur chargement historique graphiques:', err);
        }
    }

    sensorFilter.addEventListener('change', () => {
        loadInitialHistory(sensorFilter.value);
    });

    loadInitialHistory(sensorFilter.value);

    // Connexion WebSocket STOMP via SockJS
    if (window.StompJs && window.SockJS) {
        const stompClient = new StompJs.Client({
            webSocketFactory: () => new SockJS('/ws-meteo'),
            reconnectDelay: 3000,
            onConnect: () => {
                wsBadge.className = 'badge badge-status-ok';
                wsBadge.innerHTML = '<i class="bi bi-lightning-charge-fill me-1"></i> WebSocket : Connecté';
                stompClient.subscribe('/topic/mesures', (frame) => {
                    const measurement = JSON.parse(frame.body);
                    updateSummaryCards(measurement);
                    const selected = sensorFilter.value;
                    if (!selected || selected === measurement.sensorId) {
                        pushPointToCharts(measurement);
                    }
                });
            },
            onDisconnect: () => {
                wsBadge.className = 'badge bg-warning text-dark';
                wsBadge.innerHTML = '<i class="bi bi-plug me-1"></i> WebSocket : Déconnecté';
            },
            onWebSocketClose: () => {
                wsBadge.className = 'badge bg-warning text-dark';
                wsBadge.innerHTML = '<i class="bi bi-arrow-repeat me-1"></i> WebSocket : Reconnexion...';
            }
        });
        stompClient.activate();
    }
});
