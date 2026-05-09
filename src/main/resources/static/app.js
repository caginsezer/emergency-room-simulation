const API_BASE = window.location.origin + '/api/emergency';

// UI Elements
const admitForm = document.getElementById('admitForm');
const waitingList = document.getElementById('waitingList');
const treatingList = document.getElementById('treatingList');
const doctorsList = document.getElementById('doctorsList');
const waitingCount = document.getElementById('waitingCount');
const treatingCount = document.getElementById('treatingCount');
const toastContainer = document.getElementById('toastContainer');

// New UI Elements
const epidemicBtn = document.getElementById('epidemicBtn');
const quarantineCount = document.getElementById('quarantineCount');
const quarantinedList = document.getElementById('quarantinedList');
const simToggleBtn = document.getElementById('simToggleBtn');
const simStatusText = document.getElementById('simStatusText');
const statWaiting = document.getElementById('statWaiting');
const statTreating = document.getElementById('statTreating');
const statDoctors = document.getElementById('statDoctors');

const autoSpawnToggle = document.getElementById('autoSpawnToggle');
const systemLogs = document.getElementById('systemLogs');
const inventoryGrid = document.getElementById('inventoryGrid');
const restockBtn = document.getElementById('restockBtn');

// Modal Elements
const medModal = document.getElementById('medModal');
const modalTitle = document.getElementById('modalTitle');
const modalBody = document.getElementById('modalBody');
const closeModal = document.getElementById('closeModal');
const modalOkBtn = document.getElementById('modalOkBtn');

let triageChartInstance = null;
let autoSpawnInterval = null;

// Patient Generation Data
const fNames = ["Ahmet", "Ayşe", "Mehmet", "Fatma", "Can", "Elif", "Deniz", "Burak", "Kaan", "Defne"];
const lNames = ["Yılmaz", "Kaya", "Demir", "Çelik", "Şahin", "Öztürk", "Yıldız", "Aydın"];
const complaints = ["Baş ağrısı", "Göğüs ağrısı", "Mide bulantısı", "Nefes darlığı", "Yüksek ateş", "Kesik", "Trafik kazası", "Kırık", "Bilinç kaybı", "Enfeksiyon", "Köpek ısırığı", "Mide ağrısı"];
const urgencies = ["RED", "YELLOW", "YELLOW", "GREEN", "GREEN", "GREEN"]; // Weighted

// Initialize
document.addEventListener('DOMContentLoaded', () => {
    fetchDashboardData();
    // Start auto-refresh every 3 seconds
    setInterval(fetchDashboardData, 3000);
    
    // Live clock
    setInterval(updateClock, 1000);
    updateClock();
});

// Live Clock Logic
function updateClock() {
    const now = new Date();
    document.getElementById('liveClock').innerText = now.toLocaleTimeString('tr-TR');
}

// Simulation Toggle Logic
simToggleBtn.addEventListener('click', async () => {
    try {
        const res = await fetch(`${API_BASE}/simulation/toggle`, { method: 'POST' });
        if (res.ok) {
            const data = await res.json();
            updateSimUIVisuals(data.isRunning);
            if(data.isRunning) showToast('Simülasyon devam ettirildi.', 'green');
            else showToast('Simülasyon duraklatıldı.', 'yellow');
        }
    } catch(e) {
        showToast('Bağlantı hatası.', 'red');
    }
});

function updateSimUIVisuals(isRunning) {
    if (isRunning) {
        simToggleBtn.className = 'sim-toggle-btn active';
        simStatusText.innerText = 'SİMÜLASYON AKTİF';
    } else {
        simToggleBtn.className = 'sim-toggle-btn paused';
        simStatusText.innerText = 'SİMÜLASYON DURAKLATILDI';
    }
}

// Epidemic Logic
if(epidemicBtn) {
    epidemicBtn.addEventListener('click', async () => {
        try {
            const res = await fetch(`${API_BASE}/epidemic`, { method: 'POST' });
            if (res.ok) {
                const msg = await res.text();
                showToast(msg, 'red');
                addLog('☢️ ' + msg, 'red');
                triggerRedSiren();
                fetchDashboardData();
            } else {
                showToast('Hata oluştu. Simülasyon kapalı olabilir.', 'red');
            }
        } catch(e) {
            showToast('Salgın alarmı verilemedi!', 'red');
        }
    });
}

// Handle patient admission form
admitForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    
    const submitBtn = admitForm.querySelector('.submit-btn');
    submitBtn.disabled = true;
    submitBtn.innerHTML = '<span>Kayıt Ediliyor...</span>';
    
    const payload = {
        name: document.getElementById('name').value,
        age: document.getElementById('age').value,
        complaint: document.getElementById('complaint').value,
        urgencyLevel: document.querySelector('input[name="urgency"]:checked').value
    };

    try {
        const res = await fetch(`${API_BASE}/admit`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (res.ok) {
            const data = await res.json();
            const color = data.urgencyLevel === 'RED' ? 'red' : (data.urgencyLevel === 'YELLOW' ? 'yellow' : 'green');
            
            if(data.urgencyLevel === 'RED') triggerRedSiren();
            
            if (data.currentStateStr === 'QUARANTINED') {
                showToast(`🚨 Otonom Sistem: ${data.complaint} vakası yoğunluğu! Hasta Karantinaya alındı.`, 'yellow');
                addLog(`Otonom Karantina: ${data.name} -> ${data.complaint}`, 'yellow');
            } else {
                showToast(`Hasta kabul edildi: ${data.name}`, color);
                addLog(`Manuel Kabul: ${data.name} sisteme alındı. (${data.urgencyLevel})`, color);
            }
            
            admitForm.reset();
            fetchDashboardData();
        } else {
            showToast('Hata oluştu, sistem kapalı olabilir.', 'red');
            addLog('Hata: Sistem kapalı olabilir (Simülasyon Durdurulmuş)', 'red');
        }
    } catch (error) {
        showToast('Sunucuya bağlanılamadı!', 'red');
        addLog('Hata: Sunucuya bağlanılamadı.', 'red');
    } finally {
        submitBtn.disabled = false;
        submitBtn.innerHTML = '<span>Sisteme Kaydet</span>';
    }
});

// Fetch all dashboard data (Resilient Version)
async function fetchDashboardData() {
    const fetchAndRender = (endpoint, renderFn, extraFn = null) => {
        fetch(`${API_BASE}${endpoint}`)
            .then(res => {
                if (!res.ok) throw new Error(`HTTP error! status: ${res.status}`);
                return res.json();
            })
            .then(data => {
                renderFn(data);
                if (extraFn) extraFn(data);
            })
            .catch(err => {
                console.warn(`Fetch error for ${endpoint}:`, err);
                // Optional: show a small warning if inventory fails
                if (endpoint === '/inventory') {
                    inventoryGrid.innerHTML = '<p style="grid-column: 1/-1; text-align:center; padding:10px; color:var(--text-secondary); border:1px dashed var(--color-red)">Depo bağlantısı kurulamadı.</p>';
                }
            });
    };

    fetchAndRender('/patients/waiting', renderWaiting, renderTriageChart);
    fetchAndRender('/patients/quarantined', renderQuarantined);
    fetchAndRender('/patients/treating', renderTreating);
    fetchAndRender('/doctors', renderDoctors);
    fetchAndRender('/simulation/status', data => updateSimUIVisuals(data.isRunning));
    fetchAndRender('/inventory', renderInventory);
}

// Render Waiting List
function renderWaiting(patients) {
    waitingCount.innerText = patients.length;
    statWaiting.innerText = patients.length;
    waitingList.innerHTML = patients.length === 0 ? '<div style="flex:1; display:flex; align-items:center; justify-content:center; color:var(--text-secondary);"><p>Mükemmel! Bekleyen hasta yok.</p></div>' : '';
    
    patients.forEach(p => {
        const card = document.createElement('div');
        card.className = 'patient-card';
        card.innerHTML = `
            <div class="card-info">
                <h4><span class="urgency-indicator urgency-${p.urgencyLevel}"></span>${p.name}</h4>
                <p>Yaş: ${p.age} | ${p.complaint}</p>
            </div>
            <div>
                <span class="badge" style="border: 1px solid var(--panel-border)">Bekliyor</span>
            </div>
        `;
        waitingList.appendChild(card);
    });
}

// Render Quarantined List
function renderQuarantined(patients) {
    if(!quarantineCount || !quarantinedList) return;
    
    quarantineCount.innerText = patients.length;
    quarantinedList.innerHTML = patients.length === 0 ? '<div style="flex:1; display:flex; align-items:center; justify-content:center; color:var(--text-secondary);"><p>Karantinada hasta yok.</p></div>' : '';
    
    patients.forEach(p => {
        const card = document.createElement('div');
        card.className = 'patient-card';
        card.style.borderLeft = `4px solid var(--color-yellow)`;
        card.innerHTML = `
            <div class="card-info">
                <h4><span class="urgency-indicator urgency-${p.urgencyLevel}"></span>${p.name}</h4>
                <p>Yaş: ${p.age} | ${p.complaint}</p>
            </div>
            <div>
                <span class="badge" style="background:var(--color-yellow); color:#fff; border:none;">İzole</span>
            </div>
        `;
        quarantinedList.appendChild(card);
    });
}

// Render Treating List
function renderTreating(patients) {
    treatingCount.innerText = patients.length;
    statTreating.innerText = patients.length;
    treatingList.innerHTML = patients.length === 0 ? '<div style="flex:1; display:flex; align-items:center; justify-content:center; color:var(--text-secondary);"><p>Odalarda tedavi gören hasta yok.</p></div>' : '';
    
    patients.forEach(p => {
        const doctorName = p.assignedDoctor ? p.assignedDoctor.name : 'Bilinmeyen M.';
        const timeLeft = p.treatmentTimeRemaining || 0;
        const card = document.createElement('div');
        card.className = 'patient-card';
        card.style.borderLeft = `4px solid var(--color-${p.urgencyLevel.toLowerCase()})`;
        
        card.innerHTML = `
            <div class="card-info" style="cursor:pointer" onclick="showPatientDetails(${p.id})">
                <h4>${p.name}</h4>
                <p>Doktor: ${doctorName} | ⏱ Kalan: ${timeLeft}sn</p>
                <small style="color:var(--text-secondary)">Detaylar için tıkla...</small>
            </div>
            <button class="action-btn discharge-btn" onclick="dischargePatient(${p.id}, '${p.name}')">Taburcu Et</button>
        `;
        treatingList.appendChild(card);
    });
}

// Show Patient Treatment Details in Modal
async function showPatientDetails(id) {
    try {
        // We could fetch single patient details from backend if we had the endpoint
        // For now, let's look in the currently rendered treating patients
        const res = await fetch(`${API_BASE}/patients/treating`);
        const patients = await res.json();
        const p = patients.find(patient => patient.id == id);
        
        if (p) {
            const urgencyMap = { RED: 'Kırmızı (Kritik)', YELLOW: 'Sarı (Orta)', GREEN: 'Yeşil (Hafif)' };
            openModal(`${p.name} - Tedavi Detayları`, `
                <div style="display:flex; flex-direction:column; gap:10px;">
                    <p><strong>Şikayet:</strong> ${p.complaint}</p>
                    <p><strong>Yaş:</strong> ${p.age}</p>
                    <p><strong>Aciliyet:</strong> ${urgencyMap[p.urgencyLevel]}</p>
                    <p><strong>Doktor:</strong> ${p.assignedDoctor ? p.assignedDoctor.name : 'Henüz atanmadı'}</p>
                    <div style="margin-top:15px; border-top:1px solid var(--panel-border); padding-top:10px;">
                        <p style="color:var(--color-green)">🩺 Otonom sistem bu hasta için uygun ilaç ve ekipmanları (Serum, Antibiyotik vb.) rezerve etti. Taburcu edildiğinde döküm görünecektir.</p>
                    </div>
                </div>
            `);
        }
    } catch(e) { console.error(e); }
}

// Render Doctors List
function renderDoctors(doctors) {
    doctorsList.innerHTML = '';
    
    // Update active doctors stat
    const availableDocs = doctors.filter(d => d.available && !d.resting).length;
    statDoctors.innerText = availableDocs + " / " + doctors.length;
    
    doctors.forEach(d => {
        const statusColor = (d.available && !d.resting) ? 'var(--color-green)' : 'var(--color-red)';
        const statusText = d.resting ? 'Dinleniyor' : (d.available ? 'Müsait' : 'Meşgul');
        
        const card = document.createElement('div');
        card.className = `doctor-card${d.energyLevel < 20 ? ' exhausted' : ''}`;
        card.innerHTML = `
            <div class="card-info">
                <h4>${d.name}</h4>
                <p><small>${d.specialization}</small></p>
                <div class="energy-container">
                    <div class="energy-fill" style="width: ${d.energyLevel}%"></div>
                </div>
                <div style="font-size: 0.7rem; color: var(--text-secondary)">Enerji: %${d.energyLevel}</div>
            </div>
            <div style="text-align: right">
                <span class="badge" style="color: ${statusColor}; border: 1px solid ${statusColor}">${statusText}</span>
                ${d.available ? `<br><button class="rest-btn" onclick="restDoctor(${d.id})">Kahve Ver</button>` : ''}
            </div>
        `;
        doctorsList.appendChild(card);
    });
}

// Rest Doctor
async function restDoctor(id) {
    try {
        const res = await fetch(`${API_BASE}/doctors/rest/${id}`, { method: 'POST' });
        if (res.ok) {
            showToast('Doktora kahve ikram edildi, enerji topluyor.', 'accent');
            fetchDashboardData();
        }
    } catch(e) { console.error(e); }
}

// Chart.js Triage Distribution Setup
function renderTriageChart(patients) {
    const ctx = document.getElementById('triageChart').getContext('2d');
    
    let red = 0, yellow = 0, green = 0;
    patients.forEach(p => {
        if(p.urgencyLevel === 'RED') red++;
        else if(p.urgencyLevel === 'YELLOW') yellow++;
        else green++;
    });

    if(triageChartInstance) {
        triageChartInstance.data.datasets[0].data = [red, yellow, green];
        triageChartInstance.update();
    } else {
        triageChartInstance = new Chart(ctx, {
            type: 'doughnut',
            data: {
                labels: ['Kırmızı', 'Sarı', 'Yeşil'],
                datasets: [{
                    data: [red, yellow, green],
                    backgroundColor: ['#ff4757', '#ffa502', '#2ed573'],
                    borderWidth: 0
                }]
            },
            options: {
                cutout: '70%',
                plugins: {
                    legend: {
                        position: 'bottom',
                        labels: { color: '#e2e8f0', padding: 20 }
                    }
                }
            }
        });
    }
}

// Auto Spawner System
autoSpawnToggle.addEventListener('change', (e) => {
    if (e.target.checked) {
        addLog("Oto-Hasta Üretici AKTİF edildi.", "green");
        autoSpawnInterval = setInterval(spawnRandomPatient, 5000); // every 5 seconds
    } else {
        addLog("Oto-Hasta Üretici DURDURULDU.", "yellow");
        clearInterval(autoSpawnInterval);
    }
});

async function spawnRandomPatient() {
    const name = fNames[Math.floor(Math.random() * fNames.length)] + " " + lNames[Math.floor(Math.random() * lNames.length)];
    const age = Math.floor(Math.random() * 80) + 5;
    const complaint = complaints[Math.floor(Math.random() * complaints.length)];
    const urgencyLevel = urgencies[Math.floor(Math.random() * urgencies.length)];

    const payload = { name, age, complaint, urgencyLevel };

    try {
        const res = await fetch(`${API_BASE}/admit`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (res.ok) {
            const data = await res.json();
            const color = data.urgencyLevel === 'RED' ? 'red' : (data.urgencyLevel === 'YELLOW' ? 'yellow' : 'green');
            
            if(data.urgencyLevel === 'RED') triggerRedSiren();
            
            if (data.currentStateStr === 'QUARANTINED') {
                showToast(`🚨 Otonom Sistem: ${data.complaint} vakası yoğunluğu! Karantina uygulandı.`, 'yellow');
                addLog(`Oto-Karantina: ${data.name} -> ${data.complaint}`, 'yellow');
            } else {
                addLog(`Oto Kayıt: ${data.name} isimli acil hastası sisteme alındı. (${data.urgencyLevel})`, color);
            }
            
            fetchDashboardData();
        }
    } catch (e) {
        // ignore
    }
}

// System Logs Appender
function addLog(msg, type = 'accent') {
    const time = new Date().toLocaleTimeString('tr-TR');
    const log = document.createElement('div');
    log.className = `log-entry log-${type}`;
    log.innerHTML = `[${time}] ${msg}`;
    systemLogs.appendChild(log);
    systemLogs.scrollTop = systemLogs.scrollHeight;
}

// Discharge Patient
async function dischargePatient(id, name) {
    try {
        const res = await fetch(`${API_BASE}/discharge/${id}`, { method: 'POST' });
        if (res.ok) {
            let billInfo = "Fatura detayı hazırlanamadı.";
            try {
                const dischargedPatient = await res.json();
                if(dischargedPatient && dischargedPatient.finalBill) {
                    billInfo = dischargedPatient.finalBill;
                }
            } catch(e) { /* fallback if response is not json */ }
            
            showToast(`${name} başarıyla taburcu edildi.`, 'green');
            addLog(`Tedavi Tamamlandı: ${name} taburcu edildi. <br><small style="color:var(--text-secondary)">${billInfo}</small>`, 'green');
            fetchDashboardData();
        } else {
            throw new Error("Discharge request failed");
        }
    } catch (e) {
        showToast('Taburcu edilirken hata oluştu.', 'red');
        addLog(`Hata: ${name} taburcu edilemedi. Sunucu hatası olabilir.`, 'red');
        console.error("Discharge Error:", e);
    }
}

// Red Siren Trigger
function triggerRedSiren() {
    document.body.classList.add('siren-active');
    setTimeout(() => {
        document.body.classList.remove('siren-active');
    }, 2000); 
}

// ===== INVENTORY SYSTEM =====
const inventoryLabels = {
    bloodUnits: '🩸 Kan Ünitesi',
    serums: '💉 Serum',
    syringes: '🔬 Şırınga',
    painkillers: '💊 Ağrı Kesici',
    bandages: '🩹 Batikon/Sargı',
    antibiotics: '💊 Antibiyotik',
    vaccines: '💉 Aşı/Varyant'
};

// Modal Handlers
function openModal(title, content) {
    modalTitle.innerText = title;
    modalBody.innerHTML = content;
    medModal.classList.add('active');
}

closeModal.onclick = () => medModal.classList.remove('active');
modalOkBtn.onclick = () => medModal.classList.remove('active');
window.onclick = (e) => { if(e.target == medModal) medModal.classList.remove('active'); };

function renderInventory(data) {
    if (!data || Object.keys(data).length === 0) {
        inventoryGrid.innerHTML = '<p style="grid-column: 1/-1; text-align:center; padding:10px; color:var(--text-secondary)">Stok verisi alınamadı!</p>';
        return;
    }
    
    inventoryGrid.innerHTML = '';
    const drugDetails = {
        antibiotics: "Vücuttaki bakteriyel enfeksiyonlarla savaşır. Yüksek ateş ve iltihap durumlarında otonom olarak reçete edilir.",
        vaccines: "Bağışıklık kazanılması için kullanılır. Kesik, ısırık veya virüs risklerinde devreye girer.",
        painkillers: "Acı ve ağrı duyusunu azaltır. Tüm sarı ve yeşil kod hastalarında standarttır.",
        serums: "Sıvı kaybını önler ve ilaç iletimini sağlar. Acil durumlarda (Kırmızı/Sarı) kritik öneme sahiptir.",
        bloodUnits: "Ağır yaralanma ve kan kaybı durumlarında (Kırmızı Kod) hayat kurtarıcıdır.",
        syringes: "İlaç ve aşı enjeksiyonu için temel araçtır.",
        bandages: "Yara bakımı ve pansuman için kullanılır."
    };

    for (const [key, value] of Object.entries(data)) {
        const label = inventoryLabels[key] || key;
        const isLow = value <= 3;
        const item = document.createElement('div');
        item.className = `inventory-item${isLow ? ' low-stock' : ''}`;
        item.innerHTML = `<strong>${value}</strong><span>${label}</span>`;
        
        item.onclick = () => {
            const detail = drugDetails[key] || "Tıbbi sarf malzemesi.";
            openModal(label, `
                <div style="text-align:center; font-size:3rem; margin-bottom:15px;">${label.split(' ')[0]}</div>
                <p>${detail}</p>
                <div style="margin-top:20px; padding:10px; background:rgba(255,255,255,0.05); border-radius:8px;">
                    <strong>Depo Durumu:</strong> ${value} adet mevcut.
                </div>
            `);
        };
        inventoryGrid.appendChild(item);
    }
}

// Restock Button
restockBtn.addEventListener('click', async () => {
    try {
        const res = await fetch(`${API_BASE}/inventory/restock`, { method: 'POST' });
        if (res.ok) {
            showToast('Tıbbi stoklar başarıyla yenilendi!', 'green');
            addLog('DEPO: Tüm tıbbi malzemeler yeniden stoklandı.', 'accent');
            fetchDashboardData();
        }
    } catch(e) {
        showToast('Stok yenileme başarısız.', 'red');
    }
});

// Toast Notifications
function showToast(message, type = 'accent') {
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    toast.innerText = message;
    
    toastContainer.appendChild(toast);
    
    // Remove after animation (4.5s + 0.5s fadeOut)
    setTimeout(() => {
        if(toast.parentElement) toast.remove();
    }, 5000);
}
