(() => {
  const html = document.documentElement;
  const themeToggle = document.getElementById('theme-toggle');
  const langToggle = document.getElementById('lang-toggle');
  const installBtn = document.getElementById('install-pwa-btn');
  const distanceSlider = document.getElementById('distance-slider');
  const distanceLabel = document.getElementById('distance-value');
  const etaOutput = document.getElementById('eta-output');
  const batteryOutput = document.getElementById('battery-output');
  const fareOutput = document.getElementById('fare-output');
  const modeButtons = Array.from(document.querySelectorAll('[data-ride-mode]'));
  const layoutButtons = Array.from(document.querySelectorAll('[data-layout-mode]'));
  const splitPreview = document.getElementById('split-preview-shell');
  const popupProgressBar = document.getElementById('popup-progress-bar');
  const popupProgressLabel = document.getElementById('popup-progress-label');
  const simulateTurnBtn = document.getElementById('simulate-turn-btn');

  let deferredPrompt = null;
  let currentMode = 'standard';
  let currentLang = 'en';
  let chatTurns = 3;

  const COPY = {
    en: {
      subtitle: 'ZynxOS 3 • By Mahmoud',
      heroTitle: 'Meet Rabbit AI — Pure Liquid Blurry Mobility Intelligence',
      heroCopy:
        'Made for Rabbit Mobility. Built with borderless Liquid Blurry surfaces, 100% transparent Pop-up Assistant chat bubbles, responsive Split-Cluster landscape controls, and global + Egypt GPS Smart Route & Battery Estimation from Android 6 to Android 17.',
      install: 'Install App',
      themeLight: 'Light Mist',
      themeDark: 'OLED Dark',
      langBtn: 'العربية',
      popupCaption: '100% Transparent Pop-up Pill Preview',
      simulateTurn: 'Advance Chat Turn',
      estimatorTitle: 'Smart Route & Battery Estimator',
      estimatorSub: 'Real-time scooter range, travel duration, and estimated ride fare.',
      splitTitle: 'Responsive Split-Cluster Layout',
      splitSub: 'Automatically adapts when tilting phones horizontally or using foldables and tablets.'
    },
    ar: {
      subtitle: 'ZynxOS 3 • بواسطة محمود',
      heroTitle: 'تعرّف على Rabbit AI — ذكاء التنقّل بتأثير الضباب السائل',
      heroCopy:
        'مصمم لسكوترات Rabbit Mobility بواجهات ضبابية بلا حواف، وفقاعات محادثة شفافة 100% للمساعد المنبثق، وتصميم Split-Cluster للشاشات الأفقية والتابلت، وتقدير ذكي للمسار والبطارية من أندرويد 6 إلى أندرويد 17.',
      install: 'تثبيت التطبيق',
      themeLight: 'ضباب فاتح',
      themeDark: 'داكن OLED',
      langBtn: 'English',
      popupCaption: 'معاينة شريط المساعد الشفاف 100%',
      simulateTurn: 'تقدّم دورة المحادثة',
      estimatorTitle: 'مُقدّر المسار الذكي والبطارية',
      estimatorSub: 'احسب استهلاك البطارية وزمن الرحلة والتكلفة التقديرية فوراً.',
      splitTitle: 'تخطيط Split-Cluster المتجاوب',
      splitSub: 'يتحوّل تلقائياً عند تدوير الهاتف أفقياً أو على الأجهزة القابلة للطي والأجهزة اللوحية.'
    }
  };

  function applyTheme(theme) {
    html.setAttribute('data-theme', theme);
    localStorage.setItem('rabbit_pwa_theme', theme);
    if (themeToggle) {
      themeToggle.textContent = theme === 'dark' ? COPY[currentLang].themeLight : COPY[currentLang].themeDark;
    }
  }

  function applyLanguage(lang) {
    currentLang = lang;
    html.setAttribute('lang', lang);
    html.setAttribute('dir', lang === 'ar' ? 'rtl' : 'ltr');
    const c = COPY[lang];
    const map = {
      'brand-subtitle': c.subtitle,
      'hero-title': c.heroTitle,
      'hero-copy': c.heroCopy,
      'install-pwa-label': c.install,
      'popup-stage-caption': c.popupCaption,
      'simulate-turn-btn': c.simulateTurn,
      'estimator-title': c.estimatorTitle,
      'estimator-sub': c.estimatorSub,
      'split-title': c.splitTitle,
      'split-sub': c.splitSub
    };
    Object.entries(map).forEach(([id, text]) => {
      const el = document.getElementById(id);
      if (el) el.textContent = text;
    });
    if (langToggle) langToggle.textContent = c.langBtn;
    const activeTheme = html.getAttribute('data-theme') || 'dark';
    if (themeToggle) {
      themeToggle.textContent = activeTheme === 'dark' ? c.themeLight : c.themeDark;
    }
  }

  function updateEstimator() {
    if (!distanceSlider) return;
    const km = parseFloat(distanceSlider.value);
    if (distanceLabel) distanceLabel.textContent = `${km.toFixed(1)} km`;

    const profiles = {
      eco: { speedKmh: 16, batteryPerKm: 4.1, baseFare: 12, perMin: 1.9 },
      standard: { speedKmh: 21, batteryPerKm: 5.2, baseFare: 14, perMin: 2.3 },
      pro: { speedKmh: 25, batteryPerKm: 6.4, baseFare: 16, perMin: 2.8 }
    };
    const p = profiles[currentMode] || profiles.standard;
    const minutes = Math.max(3, Math.round((km / p.speedKmh) * 60));
    const battery = Math.min(98, Math.max(4, Math.round(km * p.batteryPerKm)));
    const fare = Math.round(p.baseFare + minutes * p.perMin);

    if (etaOutput) etaOutput.textContent = `${minutes} min`;
    if (batteryOutput) batteryOutput.textContent = `${battery}%`;
    if (fareOutput) fareOutput.textContent = `${fare} EGP`;
  }

  function updateChatProgress() {
    const maxTurns = 10;
    const pct = Math.min(100, Math.max(10, Math.round((chatTurns / maxTurns) * 100)));
    if (popupProgressBar) popupProgressBar.style.width = `${pct}%`;
    if (popupProgressLabel) {
      popupProgressLabel.textContent = `Turn ${chatTurns} / ${maxTurns} • ${pct}% Ready`;
    }
  }

  modeButtons.forEach((btn) => {
    btn.addEventListener('click', () => {
      currentMode = btn.getAttribute('data-ride-mode') || 'standard';
      modeButtons.forEach((b) => b.classList.toggle('is-active', b === btn));
      updateEstimator();
    });
  });

  layoutButtons.forEach((btn) => {
    btn.addEventListener('click', () => {
      const layout = btn.getAttribute('data-layout-mode') || 'split';
      layoutButtons.forEach((b) => b.classList.toggle('is-active', b === btn));
      if (splitPreview) {
        splitPreview.classList.toggle('is-split', layout === 'split');
        splitPreview.classList.toggle('is-portrait', layout === 'portrait');
      }
    });
  });

  if (distanceSlider) {
    distanceSlider.addEventListener('input', updateEstimator);
  }

  if (simulateTurnBtn) {
    simulateTurnBtn.addEventListener('click', () => {
      chatTurns = chatTurns >= 10 ? 1 : chatTurns + 1;
      updateChatProgress();
    });
  }

  if (themeToggle) {
    themeToggle.addEventListener('click', () => {
      const next = html.getAttribute('data-theme') === 'light' ? 'dark' : 'light';
      applyTheme(next);
    });
  }

  if (langToggle) {
    langToggle.addEventListener('click', () => {
      applyLanguage(currentLang === 'en' ? 'ar' : 'en');
    });
  }

  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    deferredPrompt = e;
    if (installBtn) installBtn.hidden = false;
  });

  if (installBtn) {
    installBtn.addEventListener('click', async () => {
      if (!deferredPrompt) return;
      deferredPrompt.prompt();
      await deferredPrompt.userChoice;
      deferredPrompt = null;
      installBtn.hidden = true;
    });
  }

  if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
      navigator.serviceWorker.register('./sw.js').catch(() => {});
    });
  }

  const savedTheme = localStorage.getItem('rabbit_pwa_theme') || 'dark';
  applyTheme(savedTheme);
  applyLanguage('en');
  updateEstimator();
  updateChatProgress();
})();
