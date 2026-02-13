document.addEventListener('DOMContentLoaded', () => {
    const hamburger = document.querySelector('.hamburger-menu');
    const navLinks = document.querySelector('.nav-links');

    if (hamburger && navLinks) {
        hamburger.addEventListener('click', () => {
            hamburger.classList.toggle('active');
            navLinks.classList.toggle('active');
        });

        // Close menu when clicking a link
        navLinks.querySelectorAll('a').forEach(link => {
            link.addEventListener('click', () => {
                hamburger.classList.remove('active');
                navLinks.classList.remove('active');
            });
        });
    }
});

// Modal Functions
window.openFilterModal = function () {
    const modal = document.getElementById('filterModal');
    if (modal) modal.style.display = 'flex';
}

window.closeFilterModal = function () {
    const modal = document.getElementById('filterModal');
    if (modal) modal.style.display = 'none';
}

// Close modal when clicking outside
window.onclick = function (event) {
    const modal = document.getElementById('filterModal');
    if (event.target == modal) {
        modal.style.display = "none";
    }
}

// --- Dashboard Chart Logic ---
const chartColors = ['#EF476F', '#FFD166', '#06D6A0', '#118AB2', '#073B4C', '#8D99AE', '#D90429'];
let dashboardCharts = {};
let dashboardData = {};

function getDynamicColors(count) {
    let currentColors = [...chartColors];
    while (currentColors.length < count) {
        // Generate a random hex color
        const randomColor = '#' + Math.floor(Math.random() * 16777215).toString(16).padStart(6, '0');
        currentColors.push(randomColor);
    }
    return currentColors;
}

function initDashboardCharts(data) {
    dashboardData = data;

    // Initialize Expenses
    initSingleChart('expense', 'expenseChart', 'category', 'Expenses');

    // Initialize Deposits
    initSingleChart('deposit', 'depositChart', 'bank', 'Deposits');

    // Initialize Debts
    initSingleChart('debt', 'debtChart', 'lender', 'Debts');

    // Initialize Income
    initSingleChart('income', 'incomeChart', 'member', 'Income Share');
}

function initSingleChart(type, canvasId, defaultKey, label) {
    const ctx = document.getElementById(canvasId);
    if (!ctx) return; // Guard clause if element doesn't exist

    const context = ctx.getContext('2d');
    const initialData = dashboardData[type][defaultKey];

    // Check if data exists
    if (!initialData.labels || initialData.labels.length === 0) {
        document.getElementById(canvasId).style.display = 'none';
        const noDataMsg = document.getElementById('no' + type.charAt(0).toUpperCase() + type.slice(1) + 'Data');
        if (noDataMsg) noDataMsg.style.display = 'block';
        return;
    }

    dashboardCharts[type] = new Chart(context, {
        type: 'doughnut',
        data: {
            labels: initialData.labels,
            datasets: [{
                label: label,
                data: initialData.values,
                backgroundColor: getDynamicColors(initialData.labels.length),
                borderWidth: 0
            }]
        },
        options: {
            responsive: true,
            plugins: {
                legend: { position: 'bottom', labels: { boxWidth: 12 } }
            }
        }
    });
}

function updateChart(type) {
    const filterId = type + 'Filter';
    const key = document.getElementById(filterId).value;
    const newData = dashboardData[type][key];
    const chart = dashboardCharts[type];

    if (chart) {
        chart.data.labels = newData.labels;
        chart.data.datasets[0].data = newData.values;
        chart.data.datasets[0].backgroundColor = getDynamicColors(newData.labels.length);
        chart.update();
    }
}

// Expose updateChart to global scope for HTML event handlers
window.updateChart = updateChart;
