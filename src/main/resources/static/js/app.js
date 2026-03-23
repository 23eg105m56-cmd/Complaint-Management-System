/* ── Complaint Management System · app.js ── */
document.addEventListener('DOMContentLoaded', () => {
  initStars();
  initUpload();
  initAnonToggle();
  initNotifPolling();
  initFlashAutoHide();
  initConfirms();
});

/* ── Animated star canvas ─────────────────── */
function initStars() {
  const canvas = document.getElementById('starCanvas');
  if (!canvas) return;
  const ctx = canvas.getContext('2d');
  const resize = () => { canvas.width = innerWidth; canvas.height = innerHeight; };
  resize();
  window.addEventListener('resize', resize);

  const stars = Array.from({ length: 180 }, () => ({
    x: Math.random() * canvas.width,
    y: Math.random() * canvas.height,
    r: Math.random() * 1.4 + 0.3,
    phase: Math.random() * Math.PI * 2,
    speed: Math.random() * 0.006 + 0.002,
  }));

  (function draw() {
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    stars.forEach(s => {
      s.phase += s.speed;
      const a = (Math.sin(s.phase) + 1) / 2 * 0.75 + 0.2;
      ctx.beginPath();
      ctx.arc(s.x, s.y, s.r, 0, Math.PI * 2);
      ctx.fillStyle = `rgba(200,180,255,${a})`;
      ctx.fill();
    });
    requestAnimationFrame(draw);
  })();
}

/* ── Image upload preview ─────────────────── */
function initUpload() {
  document.querySelectorAll('.upload-zone').forEach(zone => {
    const input   = zone.querySelector('input[type=file]');
    const preview = zone.querySelector('.upload-preview');
    const text    = zone.querySelector('.upload-text');
    if (!input) return;

    input.addEventListener('change', e => {
      const f = e.target.files[0];
      if (!f) return;
      if (text) { text.textContent = f.name; text.style.color = '#d8b4fe'; }
      if (preview) {
        const reader = new FileReader();
        reader.onload = ev => { preview.src = ev.target.result; preview.style.display = 'block'; };
        reader.readAsDataURL(f);
      }
    });

    ['dragover','dragenter'].forEach(ev => zone.addEventListener(ev, e => {
      e.preventDefault(); zone.classList.add('drag-over');
    }));
    ['dragleave','drop'].forEach(ev => zone.addEventListener(ev, () => zone.classList.remove('drag-over')));
    zone.addEventListener('drop', e => {
      e.preventDefault();
      if (e.dataTransfer.files.length) { input.files = e.dataTransfer.files; input.dispatchEvent(new Event('change')); }
    });
  });
}

/* ── Anonymous toggle UI ─────────────────── */
function initAnonToggle() {
  const wrap   = document.querySelector('.anon-toggle-wrap');
  const banner = document.querySelector('.anon-info-banner');
  if (!wrap || !banner) return;

  const checkbox = wrap.querySelector('input[type=checkbox]');
  if (!checkbox) return;

  const update = () => {
    if (checkbox.checked) { banner.style.display = 'flex'; banner.classList.add('visible'); }
    else                  { banner.style.display = 'none';  banner.classList.remove('visible'); }
  };

  checkbox.addEventListener('change', update);
  update(); // run on load in case pre-checked
}

/* ── Notification badge polling ──────────── */
function initNotifPolling() {
  const pill = document.getElementById('notifPill');
  if (!pill) return;

  const refresh = async () => {
    try {
      const r = await fetch('/api/notifications/count');
      if (!r.ok) return;
      const { count } = await r.json();
      pill.textContent = count > 99 ? '99+' : String(count);
      pill.style.display = count > 0 ? 'block' : 'none';
    } catch {}
  };

  refresh();
  setInterval(refresh, 30_000);
}

/* ── Flash message auto-hide ─────────────── */
function initFlashAutoHide() {
  document.querySelectorAll('.flash').forEach(el => {
    setTimeout(() => {
      el.style.transition = 'opacity .4s, transform .4s';
      el.style.opacity    = '0';
      el.style.transform  = 'translateY(-8px)';
      setTimeout(() => el.remove(), 400);
    }, 5000);
  });
}

/* ── Confirm dialogs ─────────────────────── */
function initConfirms() {
  document.querySelectorAll('[data-confirm]').forEach(form =>
    form.addEventListener('submit', e => {
      if (!confirm(form.dataset.confirm)) e.preventDefault();
    })
  );
}

/* ── Mark all notifications read ─────────── */
function markAllRead() {
  fetch('/api/notifications/mark-all-read', { method: 'POST' }).then(() => {
    const pill = document.getElementById('notifPill');
    if (pill) pill.style.display = 'none';
    document.querySelectorAll('.notif-item.unread').forEach(i => i.classList.remove('unread'));
    document.querySelectorAll('.unread-dot').forEach(d => d.remove());
  });
}
