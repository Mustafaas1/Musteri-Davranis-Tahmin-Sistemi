/**
 * KNN & Karar Ağacı - ML Sınıflandırma Paneli
 * Frontend JavaScript - API İletişimi & Grafik Oluşturma
 */

// ═══════════════════════════════════════════════════════════════
// GLOBAL DEĞİŞKENLER
// ═══════════════════════════════════════════════════════════════

const API_BASE = ''; // Aynı sunucuda çalıştığı için relative URL
let chartInstances = {};
let lastResults = null;

// ═══════════════════════════════════════════════════════════════
// BAŞLANGIÇ
// ═══════════════════════════════════════════════════════════════

document.addEventListener('DOMContentLoaded', () => {
    initSliders();
    initRadioButtons();
    checkServerStatus();
});

/**
 * Slider değerlerini güncelleme
 */
function initSliders() {
    const kSlider = document.getElementById('k-slider');
    const depthSlider = document.getElementById('depth-slider');
    const ratioSlider = document.getElementById('ratio-slider');

    kSlider.addEventListener('input', () => {
        document.getElementById('k-value').textContent = kSlider.value;
    });

    depthSlider.addEventListener('input', () => {
        document.getElementById('depth-value').textContent = depthSlider.value;
    });

    ratioSlider.addEventListener('input', () => {
        const val = parseInt(ratioSlider.value);
        document.getElementById('ratio-value').textContent = `%${val} / %${100 - val}`;
    });
}

/**
 * Radio button etkileşimleri
 */
function initRadioButtons() {
    const radios = document.querySelectorAll('.radio-card');
    radios.forEach(radio => {
        radio.addEventListener('click', () => {
            radios.forEach(r => r.classList.remove('active'));
            radio.classList.add('active');
            radio.querySelector('input').checked = true;
        });
    });
}

/**
 * Sunucu durumunu kontrol et
 */
async function checkServerStatus() {
    try {
        const response = await fetch(`${API_BASE}/api/results`);
        if (response.ok) {
            const data = await response.json();
            setStatus('connected', 'Bağlandı');
            lastResults = data;
            updateDashboard(data);
        } else if (response.status === 503) {
            setStatus('connected', 'Hazırlanıyor...');
        }
    } catch (e) {
        setStatus('error', 'Sunucu bekleniyor...');
        // 3 saniye sonra tekrar dene
        setTimeout(checkServerStatus, 3000);
    }
}

function setStatus(state, text) {
    const dot = document.getElementById('status-dot');
    const statusText = document.getElementById('status-text');
    dot.className = 'status-dot ' + state;
    statusText.textContent = text;
}

// ═══════════════════════════════════════════════════════════════
// MODEL EĞİTME
// ═══════════════════════════════════════════════════════════════

async function trainModels() {
    const btn = document.getElementById('train-btn');
    const overlay = document.getElementById('loading-overlay');

    btn.disabled = true;
    overlay.style.display = 'flex';

    const k = parseInt(document.getElementById('k-slider').value);
    const maxDepth = parseInt(document.getElementById('depth-slider').value);
    const trainRatio = parseInt(document.getElementById('ratio-slider').value) / 100;

    try {
        const response = await fetch(`${API_BASE}/api/train`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ k, maxDepth, trainRatio })
        });

        if (!response.ok) {
            throw new Error(`HTTP ${response.status}`);
        }

        const data = await response.json();
        lastResults = data;
        updateDashboard(data);
        setStatus('connected', 'Modeller hazır');

    } catch (e) {
        console.error('Eğitim hatası:', e);
        setStatus('error', 'Hata: ' + e.message);
        alert('Model eğitim hatası: ' + e.message);
    } finally {
        btn.disabled = false;
        overlay.style.display = 'none';
    }
}

// ═══════════════════════════════════════════════════════════════
// TAHMİN
// ═══════════════════════════════════════════════════════════════

async function predictCategory() {
    const gender = document.getElementById('predict-gender').value;
    const amount = parseFloat(document.getElementById('predict-amount').value);
    const price = parseFloat(document.getElementById('predict-price').value);
    const lineNetTotal = parseFloat(document.getElementById('predict-total').value);
    const brandCode = document.getElementById('predict-brand').value;
    const clientCode = document.getElementById('predict-client').value;

    try {
        const response = await fetch(`${API_BASE}/api/predict`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ gender, amount, price, lineNetTotal, brandCode, clientCode })
        });

        const data = await response.json();

        document.getElementById('predict-results').style.display = 'grid';
        document.getElementById('predict-knn-cat').textContent = data.knnPrediction || '-';
        document.getElementById('predict-dt-cat').textContent = data.dtPrediction || '-';

        // Animasyon
        document.getElementById('predict-results').classList.add('animate-in');

    } catch (e) {
        console.error('Tahmin hatası:', e);
        alert('Tahmin hatası: ' + e.message);
    }
}

// ═══════════════════════════════════════════════════════════════
// DASHBOARD GÜNCELLEME
// ═══════════════════════════════════════════════════════════════

function updateDashboard(data) {
    // Bölümleri göster
    showSection('stats-section');
    showSection('metrics-section');
    showSection('charts-section');
    showSection('report-section');
    showSection('predict-section');

    // İstatistikler
    if (data.dataStats) {
        document.getElementById('total-records').textContent = formatNumber(data.dataStats.totalRecords);
        document.getElementById('train-size').textContent = formatNumber(data.dataStats.trainSize);
        document.getElementById('test-size').textContent = formatNumber(data.dataStats.testSize);
        if (data.dataStats.categoryDistribution) {
            document.getElementById('category-count').textContent =
                Object.keys(data.dataStats.categoryDistribution).length;
        }
    }

    // KNN Metrikleri
    if (data.knn) {
        updateMetricCard('knn', data.knn);
    }

    // DT Metrikleri
    if (data.decisionTree) {
        updateMetricCard('dt', data.decisionTree);
    }

    // Grafikler
    createAccuracyChart(data);
    createTimeChart(data);
    createDistributionChart(data);

    // Confusion Matrix
    if (data.knn && data.knn.confusionMatrix) {
        createConfusionMatrix('knn-cm-container', data.knn.confusionMatrix, 'knn');
    }
    if (data.decisionTree && data.decisionTree.confusionMatrix) {
        createConfusionMatrix('dt-cm-container', data.decisionTree.confusionMatrix, 'dt');
    }

    // Sınıflandırma Raporu
    if (data.knn && data.knn.classificationReport) {
        createReportTable('knn-report-body', data.knn.classificationReport);
    }
    if (data.decisionTree && data.decisionTree.classificationReport) {
        createReportTable('dt-report-body', data.decisionTree.classificationReport);
    }
}

function updateMetricCard(prefix, metrics) {
    // Badge
    if (prefix === 'knn') {
        document.getElementById('knn-k-badge').textContent = metrics.algorithmName || 'KNN';
    } else {
        document.getElementById('dt-depth-badge').textContent = metrics.algorithmName || 'DT';
    }

    // Accuracy circle
    const accuracy = metrics.accuracy || 0;
    const circumference = 326.73;
    const offset = circumference - (accuracy * circumference);

    document.getElementById(`${prefix}-progress-ring`).style.strokeDashoffset = offset;
    document.getElementById(`${prefix}-accuracy`).textContent = (accuracy * 100).toFixed(1) + '%';

    // Details
    document.getElementById(`${prefix}-error`).textContent =
        ((metrics.errorRate || 0) * 100).toFixed(2) + '%';
    document.getElementById(`${prefix}-train-time`).textContent =
        (metrics.trainTimeMs || 0).toFixed(2) + ' ms';
    document.getElementById(`${prefix}-predict-time`).textContent =
        (metrics.predictTimeMs || 0).toFixed(2) + ' ms';
    document.getElementById(`${prefix}-total-time`).textContent =
        (metrics.totalTimeMs || 0).toFixed(2) + ' ms';
}

// ═══════════════════════════════════════════════════════════════
// GRAFİK OLUŞTURMA (Chart.js)
// ═══════════════════════════════════════════════════════════════

const chartColors = {
    knn: '#6366f1',
    knnBg: 'rgba(99, 102, 241, 0.2)',
    dt: '#22c55e',
    dtBg: 'rgba(34, 197, 94, 0.2)',
    categories: [
        '#6366f1', '#a855f7', '#ec4899', '#f43f5e', '#f59e0b',
        '#22c55e', '#06b6d4', '#3b82f6', '#8b5cf6', '#14b8a6', '#d946ef'
    ]
};

function createAccuracyChart(data) {
    const ctx = document.getElementById('accuracy-chart');
    if (!ctx) return;

    destroyChart('accuracy');

    const knnAcc = data.knn ? (data.knn.accuracy * 100) : 0;
    const dtAcc = data.decisionTree ? (data.decisionTree.accuracy * 100) : 0;

    chartInstances['accuracy'] = new Chart(ctx, {
        type: 'bar',
        data: {
            labels: ['KNN', 'Karar Ağacı'],
            datasets: [{
                label: 'Doğruluk (%)',
                data: [knnAcc, dtAcc],
                backgroundColor: [chartColors.knnBg, chartColors.dtBg],
                borderColor: [chartColors.knn, chartColors.dt],
                borderWidth: 2,
                borderRadius: 8,
                barThickness: 60
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            plugins: {
                legend: { display: false },
                tooltip: {
                    callbacks: {
                        label: (ctx) => `Doğruluk: ${ctx.raw.toFixed(2)}%`
                    }
                }
            },
            scales: {
                y: {
                    beginAtZero: true,
                    max: 100,
                    grid: { color: 'rgba(100,116,139,0.1)' },
                    ticks: { color: '#94a3b8', callback: (v) => v + '%' }
                },
                x: {
                    grid: { display: false },
                    ticks: { color: '#94a3b8' }
                }
            }
        }
    });
}

function createTimeChart(data) {
    const ctx = document.getElementById('time-chart');
    if (!ctx) return;

    destroyChart('time');

    const knnTrain = data.knn ? data.knn.trainTimeMs : 0;
    const knnPredict = data.knn ? data.knn.predictTimeMs : 0;
    const dtTrain = data.decisionTree ? data.decisionTree.trainTimeMs : 0;
    const dtPredict = data.decisionTree ? data.decisionTree.predictTimeMs : 0;

    chartInstances['time'] = new Chart(ctx, {
        type: 'bar',
        data: {
            labels: ['KNN', 'Karar Ağacı'],
            datasets: [
                {
                    label: 'Eğitim Süresi (ms)',
                    data: [knnTrain, dtTrain],
                    backgroundColor: [chartColors.knnBg, chartColors.dtBg],
                    borderColor: [chartColors.knn, chartColors.dt],
                    borderWidth: 2,
                    borderRadius: 8
                },
                {
                    label: 'Tahmin Süresi (ms)',
                    data: [knnPredict, dtPredict],
                    backgroundColor: ['rgba(168, 85, 247, 0.2)', 'rgba(6, 182, 212, 0.2)'],
                    borderColor: ['#a855f7', '#06b6d4'],
                    borderWidth: 2,
                    borderRadius: 8
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            plugins: {
                legend: {
                    labels: { color: '#94a3b8', font: { size: 11 } }
                },
                tooltip: {
                    callbacks: {
                        label: (ctx) => `${ctx.dataset.label}: ${ctx.raw.toFixed(2)} ms`
                    }
                }
            },
            scales: {
                y: {
                    beginAtZero: true,
                    grid: { color: 'rgba(100,116,139,0.1)' },
                    ticks: { color: '#94a3b8', callback: (v) => v + ' ms' }
                },
                x: {
                    grid: { display: false },
                    ticks: { color: '#94a3b8' }
                }
            }
        }
    });
}

function createDistributionChart(data) {
    const ctx = document.getElementById('distribution-chart');
    if (!ctx || !data.dataStats || !data.dataStats.categoryDistribution) return;

    destroyChart('distribution');

    const dist = data.dataStats.categoryDistribution;
    const labels = Object.keys(dist);
    const values = Object.values(dist);

    chartInstances['distribution'] = new Chart(ctx, {
        type: 'doughnut',
        data: {
            labels: labels,
            datasets: [{
                data: values,
                backgroundColor: chartColors.categories.slice(0, labels.length),
                borderColor: 'rgba(10, 14, 26, 0.8)',
                borderWidth: 2,
                hoverOffset: 8
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            plugins: {
                legend: {
                    position: 'right',
                    labels: {
                        color: '#94a3b8',
                        font: { size: 10 },
                        padding: 8,
                        usePointStyle: true,
                        pointStyleWidth: 10
                    }
                },
                tooltip: {
                    callbacks: {
                        label: (ctx) => {
                            const total = ctx.dataset.data.reduce((a, b) => a + b, 0);
                            const pct = ((ctx.raw / total) * 100).toFixed(1);
                            return `${ctx.label}: ${ctx.raw} (%${pct})`;
                        }
                    }
                }
            }
        }
    });
}

// ═══════════════════════════════════════════════════════════════
// CONFUSION MATRIX (ISIL HARİTA)
// ═══════════════════════════════════════════════════════════════

function createConfusionMatrix(containerId, matrix, type) {
    const container = document.getElementById(containerId);
    if (!container || !matrix) return;

    const categories = Object.keys(matrix);
    const maxVal = getMaxMatrixValue(matrix);

    let html = '<table class="cm-table">';

    // Header
    html += '<tr><th></th>';
    categories.forEach(cat => {
        const shortName = shortenCategory(cat);
        html += `<th title="${cat}">${shortName}</th>`;
    });
    html += '</tr>';

    // Rows
    categories.forEach(actual => {
        html += `<tr><th class="cm-row-header" title="${actual}">${shortenCategory(actual)}</th>`;
        categories.forEach(predicted => {
            const val = matrix[actual][predicted] || 0;
            const intensity = maxVal > 0 ? val / maxVal : 0;
            const bgColor = type === 'knn'
                ? `rgba(99, 102, 241, ${0.1 + intensity * 0.8})`
                : `rgba(34, 197, 94, ${0.1 + intensity * 0.8})`;
            const textColor = intensity > 0.5 ? '#fff' : '#94a3b8';

            html += `<td class="cm-cell" style="background:${bgColor};color:${textColor}" title="${actual} → ${predicted}: ${val}">${val}</td>`;
        });
        html += '</tr>';
    });

    html += '</table>';
    container.innerHTML = html;
}

function getMaxMatrixValue(matrix) {
    let max = 0;
    for (const row of Object.values(matrix)) {
        for (const val of Object.values(row)) {
            if (val > max) max = val;
        }
    }
    return max;
}

function shortenCategory(name) {
    if (!name) return '';
    // Kısa isim oluştur
    const words = name.split(' ');
    if (name.length <= 8) return name;
    if (words.length === 1) return name.substring(0, 6) + '.';
    return words.map(w => w.charAt(0)).join('');
}

// ═══════════════════════════════════════════════════════════════
// SINIFLANDIRMA RAPORU TABLOSU
// ═══════════════════════════════════════════════════════════════

function createReportTable(bodyId, report) {
    const body = document.getElementById(bodyId);
    if (!body || !report) return;

    let html = '';
    for (const [category, metrics] of Object.entries(report)) {
        const precision = (metrics.precision * 100).toFixed(1);
        const recall = (metrics.recall * 100).toFixed(1);
        const f1 = (metrics.f1Score * 100).toFixed(1);

        html += `<tr>
            <td title="${category}">${category}</td>
            <td>${precision}%</td>
            <td>${recall}%</td>
            <td>${f1}%</td>
        </tr>`;
    }

    body.innerHTML = html;
}

// ═══════════════════════════════════════════════════════════════
// YARDIMCI FONKSİYONLAR
// ═══════════════════════════════════════════════════════════════

function showSection(id) {
    const el = document.getElementById(id);
    if (el) {
        el.style.display = '';
        el.classList.add('animate-in');
    }
}

function formatNumber(num) {
    if (num === undefined || num === null) return '-';
    return num.toLocaleString('tr-TR');
}

function destroyChart(name) {
    if (chartInstances[name]) {
        chartInstances[name].destroy();
        delete chartInstances[name];
    }
}
