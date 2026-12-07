import { sfx } from './audio/sfx.js';
import {
  CATEGORY_LABELS,
  QUESTIONS_DB,
  generateExamDeck,
  getUniqueSignsCatalog,
} from './data/questionsDb.js';
import { getSignCanvas } from './three/textures.js';
import { DrivingWorld } from './three/world.js';
import { renderQuestionDiagram } from './ui/junctionDiagram.js';

const PERSIAN_DIGITS = ['۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹'];

function toFa(value) {
  return String(value).replace(/\d/g, (d) => PERSIAN_DIGITS[Number(d)]);
}

function formatTimer(totalSec) {
  const sec = Math.max(0, Math.floor(totalSec));
  const m = String(Math.floor(sec / 60)).padStart(2, '0');
  const s = String(sec % 60).padStart(2, '0');
  return `${m}:${s}`;
}

function formatFaDate(ts) {
  try {
    const d = new Date(ts);
    const datePart = new Intl.DateTimeFormat('fa-IR-u-nu-latn', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
    }).format(d);
    const timePart = new Intl.DateTimeFormat('fa-IR-u-nu-latn', {
      hour: '2-digit',
      minute: '2-digit',
      hour12: false,
    }).format(d);
    return toFa(`${datePart} ${timePart}`);
  } catch {
    return 'ثبت‌شده';
  }
}

const HISTORY_STORAGE_KEY = 'aeenran_history_v2';
const LEGACY_STORAGE_KEY = 'aeenran_last_result_v1';

const CATEGORY_META = [
  {
    key: 'signs',
    title: 'تابلوها و علائم راهنمایی',
    desc: 'بازدارنده، اخطاری، انتظامی، اخباری و تابلوهای مکمل',
    icon: `<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2"><polygon points="12 3 22 20 2 20"/><line x1="12" y1="9" x2="12" y2="14"/><circle cx="12" cy="17" r="0.8" fill="currentColor"/></svg>`,
  },
  {
    key: 'right_of_way',
    title: 'حق تقدم در تقاطع‌ها و میادین',
    desc: 'چهارراه هم‌عرض، سه‌راهی، میدان، خیابان اصلی و خودروی امدادی',
    icon: `<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2v20M2 12h20"/><circle cx="12" cy="12" r="3"/></svg>`,
  },
  {
    key: 'technical_safety',
    title: 'فنی خودرو و کمک‌های اولیه',
    desc: 'سیستم ترمز، موتور، لاستیک، باتری، تجهیزات ایمنی و امداد',
    icon: `<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2"><path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"/></svg>`,
  },
  {
    key: 'speed_highway',
    title: 'سرعت مجاز و مقررات بزرگراه',
    desc: 'سقف سرعت در شهر، جاده، آزادراه، شب و شرایط جوی نامساعد',
    icon: `<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 14l4-4"/><path d="M3.34 19a10 10 0 1 1 17.32 0"/></svg>`,
  },
  {
    key: 'overtaking_parking',
    title: 'سبقت، پارک و فواصل ایمنی',
    desc: 'قوانین سبقت مجاز و ممنوع، توقف کنار خیابان و فاصله طولی',
    icon: `<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="4" width="18" height="16" rx="3"/><path d="M9 16V8h4a2.5 2.5 0 0 1 0 5H9"/></svg>`,
  },
  {
    key: 'lights_pedestrians',
    title: 'چراغ‌های راهنمایی و عابر پیاده',
    desc: 'چراغ چشمک‌زن، خط‌کشی عابر پیاده، فرمان پلیس و قوانین شب',
    icon: `<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2"><rect x="7" y="2" width="10" height="20" rx="3"/><circle cx="12" cy="7" r="1.8"/><circle cx="12" cy="12" r="1.8"/><circle cx="12" cy="17" r="1.8"/></svg>`,
  },
];

const TAB_TITLES = {
  exam: 'آزمون آیین‌نامه',
  game: 'آموزش با بازی',
  categories: 'دسته‌بندی آزمون‌ها',
  profile: 'پروفایل و کارنامه',
};

const els = {
  canvasContainer: document.getElementById('canvas-container'),
  webglFallback: document.getElementById('webgl-fallback'),
  appShell: document.getElementById('app-shell'),
  shellTitle: document.getElementById('shell-title'),
  subTabBar: document.getElementById('sub-tab-bar'),
  btnTopbarSound: document.getElementById('btn-topbar-sound'),
  bottomNav: document.getElementById('bottom-nav'),
  tabViews: {
    exam: document.getElementById('view-exam'),
    game: document.getElementById('view-game'),
    categories: document.getElementById('view-categories'),
    profile: document.getElementById('view-profile'),
  },

  // Exam Tab
  examReadinessTag: document.getElementById('exam-readiness-tag'),
  btnExamStyleSheet: document.getElementById('btn-exam-style-sheet'),
  btnExamStyleDrive: document.getElementById('btn-exam-style-drive'),
  btnLaunchExam: document.getElementById('btn-launch-exam'),

  // Exam & Game Render Controls
  examRenderModeNote: document.getElementById('exam-render-mode-note'),
  btnRender3d: document.getElementById('btn-render-3d'),
  btnRender2d: document.getElementById('btn-render-2d'),
  renderModeNote: document.getElementById('render-mode-note'),

  // Categories Tab
  subviewTopics: document.getElementById('subview-topics'),
  subviewSignsGuide: document.getElementById('subview-signs-guide'),
  categoriesGrid: document.getElementById('categories-grid'),
  signsSearchInput: document.getElementById('signs-search-input'),
  signsCatalogGrid: document.getElementById('signs-catalog-grid'),

  // Profile Tab
  btnProfileSound: document.getElementById('btn-profile-sound'),
  profileSoundLabel: document.getElementById('profile-sound-label'),
  btnProfileRender: document.getElementById('btn-profile-render'),
  profileRenderLabel: document.getElementById('profile-render-label'),
  btnProfileClear: document.getElementById('btn-profile-clear'),
  profileTotalExams: document.getElementById('profile-total-exams'),
  profileAvgScore: document.getElementById('profile-avg-score'),
  historyList: document.getElementById('history-list'),

  // Theory Quiz View
  theoryQuizView: document.getElementById('theory-quiz-view'),
  btnTheoryExit: document.getElementById('btn-theory-exit'),
  theoryTitle: document.getElementById('theory-title'),
  theoryTimer: document.getElementById('theory-timer'),
  theoryProgressFill: document.getElementById('theory-progress-fill'),
  tCategory: document.getElementById('t-category'),
  tNumber: document.getElementById('t-number'),
  tPassHint: document.getElementById('t-pass-hint'),
  tVisualWrap: document.getElementById('t-visual-wrap'),
  tSignCanvas: document.getElementById('t-sign-canvas'),
  tDiagramCanvas: document.getElementById('t-diagram-canvas'),
  tQuestionText: document.getElementById('t-question-text'),
  tOptions: document.getElementById('t-options'),
  tFeedback: document.getElementById('t-feedback'),
  tFeedbackVerdict: document.getElementById('t-feedback-verdict'),
  tFeedbackExp: document.getElementById('t-feedback-exp'),
  tCorrectCount: document.getElementById('t-correct-count'),
  tWrongCount: document.getElementById('t-wrong-count'),
  btnTheoryNext: document.getElementById('btn-theory-next'),

  // 3D Driving Game HUD & Bottom Sheets
  hudTop: document.getElementById('hud-top'),
  btnDriveExit: document.getElementById('btn-drive-exit'),
  hudModeLabel: document.getElementById('hud-mode-label'),
  hudProgress: document.getElementById('hud-progress'),
  hudCorrect: document.getElementById('hud-correct'),
  hudWrong: document.getElementById('hud-wrong'),
  hudSpeed: document.getElementById('hud-speed'),
  btnMute: document.getElementById('btn-mute'),
  junctionPreviewCard: document.getElementById('junction-preview-card'),
  jpTitle: document.getElementById('jp-title'),
  jpLegend: document.getElementById('jp-legend'),
  junctionPreviewCanvas: document.getElementById('junction-preview-canvas'),
  drivingBar: document.getElementById('driving-bar'),
  drivingStatusText: document.getElementById('driving-status-text'),
  btnBoost: document.getElementById('btn-boost'),
  quizDock: document.getElementById('quiz-dock'),
  qCategory: document.getElementById('q-category'),
  qNumber: document.getElementById('q-number'),
  qPassHint: document.getElementById('q-pass-hint'),
  qSignWrap: document.getElementById('q-sign-wrap'),
  qSignPreview: document.getElementById('q-sign-preview'),
  qText: document.getElementById('q-text'),
  qOptions: document.getElementById('q-options'),
  qFeedback: document.getElementById('q-feedback'),
  feedbackVerdict: document.getElementById('feedback-verdict'),
  feedbackExplanation: document.getElementById('feedback-explanation'),
  btnNext: document.getElementById('btn-next'),

  // Results Overlay
  resultsOverlay: document.getElementById('results-overlay'),
  btnResClose: document.getElementById('btn-res-close'),
  resModeTag: document.getElementById('res-mode-tag'),
  resVerdictTag: document.getElementById('res-verdict-tag'),
  resTitle: document.getElementById('res-title'),
  resSubtitle: document.getElementById('res-subtitle'),
  resScore: document.getElementById('res-score'),
  resCorrect: document.getElementById('res-correct'),
  resWrong: document.getElementById('res-wrong'),
  resPercent: document.getElementById('res-percent'),
  reviewHeading: document.getElementById('review-heading'),
  reviewList: document.getElementById('review-list'),
  btnRetry: document.getElementById('btn-retry'),
  btnBackMenu: document.getElementById('btn-back-menu'),
};

const state = {
  activeTab: 'exam', // 'exam' | 'game' | 'categories' | 'profile'
  categoriesSubTab: 'topics', // 'topics' | 'signs_guide'
  categoryQuestionCount: 10,
  signsFilter: 'all',
  signsSearch: '',
  examStyle: 'sheet', // 'sheet' | 'drive'
  renderMode: '3d', // '3d' | '2d'
  muted: false,

  // Active session state
  sessionType: 'none', // 'none' | 'sheet' | 'drive'
  mode: 'official', // 'official' | 'practice'
  categoryFilter: 'all',
  sessionTitle: 'آزمون ۳۰ سوالی',
  deck: [],
  currentIndex: 0,
  correctCount: 0,
  wrongCount: 0,
  answeredCurrent: false,
  mistakes: [],
  phase: 'menu', // 'menu' | 'driving' | 'question' | 'feedback' | 'results'
  lastConfig: null,

  // Timer for Theory Sheet Quiz
  timerHandle: null,
  timerSeconds: 0,
  timerIsCountdown: false,
};

const SIGNS_CATALOG = getUniqueSignsCatalog();

function loadHistory() {
  try {
    const raw = localStorage.getItem(HISTORY_STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed)) return parsed;
    }
    const legacy = localStorage.getItem(LEGACY_STORAGE_KEY);
    if (legacy) {
      const l = JSON.parse(legacy);
      if (typeof l.correct === 'number' && typeof l.total === 'number') {
        return [
          {
            title: 'آزمون ۳۰ سوالی',
            category: 'all',
            delivery: 'drive',
            correct: l.correct,
            total: l.total,
            passed: Boolean(l.passed),
            timestamp: Date.now(),
          },
        ];
      }
    }
  } catch {
    // نادیده گرفتن خطای حافظه
  }
  return [];
}

function saveHistoryEntry(entry) {
  try {
    const list = loadHistory();
    list.unshift(entry);
    localStorage.setItem(HISTORY_STORAGE_KEY, JSON.stringify(list.slice(0, 30)));
  } catch {
    // نادیده گرفتن
  }
  renderProfileAndHistory();
  renderCategoriesGrid();
}

function clearHistory() {
  try {
    localStorage.removeItem(HISTORY_STORAGE_KEY);
    localStorage.removeItem(LEGACY_STORAGE_KEY);
  } catch {
    // نادیده گرفتن
  }
  renderProfileAndHistory();
  renderCategoriesGrid();
}

const world = new DrivingWorld(els.canvasContainer, {
  onWebGLError: () => {
    if (state.sessionType === 'drive') {
      els.webglFallback.classList.remove('hidden');
    }
  },
  onSpeedChange: (kmh) => {
    els.hudSpeed.innerHTML = `${kmh} <small>km/h</small>`;
  },
  onReachQuestion: (idx) => {
    openDriveQuestion(idx);
  },
  onHardBrake: () => {
    sfx.playBrake();
  },
  onFrameUpdate: (elapsed) => {
    if (
      !els.junctionPreviewCard.classList.contains('hidden') &&
      els.junctionPreviewCanvas.dataset.mode === 'live'
    ) {
      world.renderJunctionPreview(els.junctionPreviewCanvas, elapsed);
    }
  },
  onRouteFinished: () => {
    showResults();
  },
});

function syncRenderModeUI() {
  const is3d = state.renderMode === '3d';
  document.querySelectorAll('button[data-render-mode]').forEach((btn) => {
    const active = btn.dataset.renderMode === state.renderMode;
    btn.classList.toggle('is-active', active);
    btn.setAttribute('aria-pressed', String(active));
  });
  els.profileRenderLabel.textContent = is3d ? 'نمایش: سه‌بعدی' : 'نمایش: دوبعدی';
}

function setRenderMode(mode, fromUser = false) {
  const notes = [els.renderModeNote, els.examRenderModeNote].filter(Boolean);
  if (mode === '3d') {
    const ok3d = world.setRenderMode('3d');
    if (ok3d) {
      state.renderMode = '3d';
      notes.forEach((n) => n.classList.add('hidden'));
    } else {
      state.renderMode = '2d';
      world.setRenderMode('2d');
      if (fromUser) {
        const msg = 'گرافیک سه‌بعدی (WebGL2) در این دستگاه فعال نیست؛ نمای دوبعدی فعال شد.';
        notes.forEach((n) => {
          n.textContent = msg;
          n.classList.remove('hidden');
        });
      }
    }
  } else {
    state.renderMode = '2d';
    world.setRenderMode('2d');
    notes.forEach((n) => n.classList.add('hidden'));
  }
  syncRenderModeUI();
}

setRenderMode(world.isWebGLAvailable() ? '3d' : '2d', false);

function toggleMute() {
  state.muted = !state.muted;
  sfx.setMuted(state.muted);
  els.btnMute.classList.toggle('is-muted', state.muted);
  els.btnMute.setAttribute('aria-pressed', String(state.muted));
  els.btnTopbarSound.classList.toggle('is-muted', state.muted);
  els.btnTopbarSound.setAttribute('aria-pressed', String(state.muted));
  els.profileSoundLabel.textContent = state.muted ? 'صدا: بی‌صدا' : 'صدا: روشن';
}

/* =========================================================
   Navigation & Shell Tabs
   ========================================================= */
function switchTab(tab) {
  state.activeTab = tab;
  els.shellTitle.textContent = TAB_TITLES[tab] || 'آیین‌ران';

  Object.entries(els.tabViews).forEach(([k, el]) => {
    el.classList.toggle('hidden', k !== tab);
  });

  els.bottomNav.querySelectorAll('.nav-tab').forEach((btn) => {
    const active = btn.dataset.tab === tab;
    btn.classList.toggle('is-active', active);
    if (active) {
      btn.setAttribute('aria-current', 'page');
    } else {
      btn.removeAttribute('aria-current');
    }
  });

  renderSubTabBar();
  if (tab === 'profile') renderProfileAndHistory();
  if (tab === 'categories') {
    renderCategoriesGrid();
    if (state.categoriesSubTab === 'signs_guide') {
      renderSignsCatalog();
    }
  }
}

function renderSubTabBar() {
  if (state.activeTab === 'categories') {
    els.subTabBar.classList.remove('hidden');
    els.subTabBar.innerHTML = '';
    const subTabs = [
      { id: 'topics', label: 'تست‌های موضوعی' },
      { id: 'signs_guide', label: 'آموزش تابلوها' },
    ];
    subTabs.forEach((st) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = `sub-tab-btn ${state.categoriesSubTab === st.id ? 'is-active' : ''}`;
      btn.setAttribute('role', 'tab');
      btn.setAttribute('aria-selected', String(state.categoriesSubTab === st.id));
      btn.textContent = st.label;
      btn.addEventListener('click', () => {
        state.categoriesSubTab = st.id;
        els.subviewTopics.classList.toggle('hidden', st.id !== 'topics');
        els.subviewSignsGuide.classList.toggle('hidden', st.id !== 'signs_guide');
        renderSubTabBar();
        if (st.id === 'signs_guide') renderSignsCatalog();
      });
      els.subTabBar.appendChild(btn);
    });
  } else {
    els.subTabBar.classList.add('hidden');
    els.subTabBar.innerHTML = '';
  }
}

/* =========================================================
   Categories & Signs Catalog Rendering
   ========================================================= */
function renderCategoriesGrid() {
  const history = loadHistory();
  const counts = {};
  QUESTIONS_DB.forEach((q) => {
    counts[q.category] = (counts[q.category] || 0) + 1;
  });

  els.categoriesGrid.innerHTML = '';
  CATEGORY_META.forEach((cat) => {
    const totalAvailable = counts[cat.key] || 0;
    const catEntries = history.filter((h) => h.category === cat.key);
    let bestPct = null;
    catEntries.forEach((e) => {
      const pct = Math.round((e.correct / Math.max(1, e.total)) * 100);
      if (bestPct === null || pct > bestPct) bestPct = pct;
    });

    const card = document.createElement('div');
    card.className = 'android-card cat-card';

    const statusBadge =
      bestPct !== null
        ? `<span class="corner-tag-status ${bestPct >= 90 ? 'status-ok' : 'status-info'} tabular">بهترین: ${toFa(bestPct)}٪</span>`
        : `<span class="corner-tag-status status-neutral tabular">${toFa(totalAvailable)} سوال</span>`;

    card.innerHTML = `
      <div class="card-corner-row">
        <span class="corner-tag-dark tabular">${toFa(totalAvailable)} سوال</span>
        ${statusBadge}
      </div>
      <div class="cat-card-body">
        <div class="cat-card-head">
          <span class="cat-icon-box" aria-hidden="true">${cat.icon}</span>
          <div>
            <h3 class="cat-title">${cat.title}</h3>
            <p class="cat-meta">${cat.desc}</p>
          </div>
        </div>
        <div class="cat-actions">
          <button type="button" class="btn-navy-full" data-start-cat="${cat.key}" data-delivery="sheet">
            <span>تست سریع (${toFa(Math.min(state.categoryQuestionCount, totalAvailable))})</span>
          </button>
          <button type="button" class="btn-outline-navy btn-sm" data-start-cat="${cat.key}" data-delivery="drive">
            <span>در بازی</span>
          </button>
        </div>
      </div>
    `;
    els.categoriesGrid.appendChild(card);
  });

  els.categoriesGrid.querySelectorAll('button[data-start-cat]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const catKey = btn.dataset.startCat;
      const delivery = btn.dataset.delivery;
      const catLabel = CATEGORY_LABELS[catKey] || 'تست موضوعی';
      startSession({
        mode: 'practice',
        categoryFilter: catKey,
        count: state.categoryQuestionCount,
        delivery,
        title: catLabel,
      });
    });
  });
}

function renderSignsCatalog() {
  const query = state.signsSearch.trim();
  const filtered = SIGNS_CATALOG.filter((item) => {
    if (state.signsFilter !== 'all' && item.group !== state.signsFilter) return false;
    if (!query) return true;
    return (
      item.title.includes(query) ||
      item.explanation.includes(query) ||
      item.question.includes(query)
    );
  });

  els.signsCatalogGrid.innerHTML = '';
  if (filtered.length === 0) {
    const empty = document.createElement('div');
    empty.className = 'android-card empty-history-card';
    empty.textContent = 'تابلویی با این عبارت پیدا نشد.';
    els.signsCatalogGrid.appendChild(empty);
    return;
  }

  filtered.forEach((item) => {
    const card = document.createElement('div');
    card.className = 'android-card sign-catalog-card';

    const wrap = document.createElement('div');
    wrap.className = 'sign-catalog-canvas-wrap';
    const c = document.createElement('canvas');
    c.width = 96;
    c.height = 96;
    const src = getSignCanvas(item.signKey);
    if (src) {
      c.getContext('2d').drawImage(src, 0, 0, 96, 96);
    }
    wrap.appendChild(c);

    const info = document.createElement('div');
    info.className = 'sign-catalog-info';

    const title = document.createElement('h3');
    title.className = 'sign-catalog-title';
    title.textContent = item.title;

    const exp = document.createElement('p');
    exp.className = 'sign-catalog-exp';
    exp.textContent = item.explanation;

    info.append(title, exp);
    card.append(wrap, info);
    els.signsCatalogGrid.appendChild(card);
  });
}

/* =========================================================
   Profile & History Rendering (Screenshot 1 & 2)
   ========================================================= */
function renderProfileAndHistory() {
  const list = loadHistory();
  const totalCount = list.length;
  const passedCount = list.filter((x) => x.passed).length;
  const avgPct =
    totalCount > 0
      ? Math.round(
          list.reduce((sum, x) => sum + (x.correct / Math.max(1, x.total)) * 100, 0) / totalCount,
        )
      : 0;

  els.profileTotalExams.textContent = `${toFa(totalCount)} آزمون`;
  els.profileAvgScore.textContent = `${toFa(avgPct)}٪ (قبولی: ${toFa(passedCount)})`;

  // Update Exam Tab readiness badge
  const officialRuns = list.filter((x) => x.mode === 'official');
  if (officialRuns.length > 0) {
    const last = officialRuns[0];
    els.examReadinessTag.textContent = last.passed
      ? `آخرین آزمون: ${toFa(last.correct)} از ${toFa(last.total)}`
      : `آخرین: ${toFa(last.correct)} از ${toFa(last.total)}`;
    els.examReadinessTag.className = `corner-tag-status tabular ${last.passed ? 'status-ok' : 'status-err'}`;
  } else {
    els.examReadinessTag.textContent = 'آماده شروع';
    els.examReadinessTag.className = 'corner-tag-status status-neutral';
  }

  els.historyList.innerHTML = '';
  if (list.length === 0) {
    const empty = document.createElement('div');
    empty.className = 'android-card empty-history-card';
    empty.textContent = 'هنوز آزمونی ثبت نشده است. اولین آزمون یا بازی آموزشی خود را شروع کنید.';
    els.historyList.appendChild(empty);
    return;
  }

  list.forEach((item) => {
    const pct = Math.round((item.correct / Math.max(1, item.total)) * 100);
    const wrong = Math.max(0, item.total - item.correct);
    const card = document.createElement('div');
    card.className = 'android-card';
    card.innerHTML = `
      <div class="card-corner-row">
        <span class="corner-tag-dark">${item.title || 'آزمون آیین‌نامه'}</span>
        <span class="corner-tag-status ${item.passed ? 'status-ok' : 'status-err'}">
          ${item.passed ? 'قبول شده' : 'مردود'}
        </span>
      </div>
      <div class="history-card-body">
        <div class="kv-list">
          <div class="kv-row">
            <span class="kv-label">نمره کسب‌شده :</span>
            <strong class="kv-val tabular">${toFa(item.correct)} از ${toFa(item.total)}</strong>
          </div>
          <div class="kv-row">
            <span class="kv-label">درصد صحت پاسخ‌ها :</span>
            <strong class="kv-val tabular">${toFa(pct)}٪</strong>
          </div>
          <div class="kv-row">
            <span class="kv-label">پاسخ‌های اشتباه :</span>
            <strong class="kv-val text-err tabular">${toFa(wrong)}</strong>
          </div>
          <div class="kv-row">
            <span class="kv-label">نوع اجرا :</span>
            <strong class="kv-val">${item.delivery === 'drive' ? 'شبیه‌ساز رانندگی' : 'برگه آزمون'}</strong>
          </div>
        </div>
      </div>
      <div class="corner-bottom-row">
        <span class="corner-date-tag tabular">${formatFaDate(item.timestamp)}</span>
      </div>
    `;
    els.historyList.appendChild(card);
  });
}

/* =========================================================
   Session Orchestration (Theory Sheet vs 3D Driving Game)
   ========================================================= */
function stopTheoryTimer() {
  if (state.timerHandle) {
    window.clearInterval(state.timerHandle);
    state.timerHandle = null;
  }
}

function startTheoryTimer(isOfficial) {
  stopTheoryTimer();
  state.timerIsCountdown = isOfficial;
  state.timerSeconds = isOfficial ? 20 * 60 : 0;
  els.theoryTimer.textContent = formatTimer(state.timerSeconds);

  state.timerHandle = window.setInterval(() => {
    if (state.sessionType !== 'sheet' || state.phase === 'results') {
      stopTheoryTimer();
      return;
    }
    if (state.timerIsCountdown) {
      state.timerSeconds -= 1;
      els.theoryTimer.textContent = formatTimer(state.timerSeconds);
      if (state.timerSeconds <= 0) {
        stopTheoryTimer();
        showResults();
      }
    } else {
      state.timerSeconds += 1;
      els.theoryTimer.textContent = formatTimer(state.timerSeconds);
    }
  }, 1000);
}

function startSession({ mode = 'official', categoryFilter = 'all', count = 10, delivery = 'sheet', title = '' }) {
  state.lastConfig = { mode, categoryFilter, count, delivery, title };
  state.mode = mode;
  state.categoryFilter = categoryFilter;
  state.deck = generateExamDeck(mode, categoryFilter, count, delivery);
  state.currentIndex = 0;
  state.correctCount = 0;
  state.wrongCount = 0;
  state.answeredCurrent = false;
  state.mistakes = [];
  state.sessionTitle =
    title || (mode === 'official' ? 'آزمون ۳۰ سوالی آیین‌نامه' : CATEGORY_LABELS[categoryFilter] || 'تمرین');

  els.resultsOverlay.classList.add('hidden');
  els.appShell.classList.add('hidden');

  if (delivery === 'drive') {
    state.sessionType = 'drive';
    state.phase = 'driving';
    els.theoryQuizView.classList.add('hidden');
    els.quizDock.classList.add('hidden');
    els.junctionPreviewCard.classList.add('hidden');
    els.hudTop.classList.remove('hidden');
    els.drivingBar.classList.remove('hidden');
    els.hudModeLabel.textContent = state.sessionTitle;
    els.drivingStatusText.textContent = `در حال رانندگی به سمت سوال ${toFa(1)} از ${toFa(state.deck.length)}...`;
    updateDriveHud();
    world.setRenderMode(state.renderMode);
    world.loadExamRoute(state.deck);
  } else {
    state.sessionType = 'sheet';
    state.phase = 'question';
    els.hudTop.classList.add('hidden');
    els.drivingBar.classList.add('hidden');
    els.quizDock.classList.add('hidden');
    els.junctionPreviewCard.classList.add('hidden');
    els.theoryQuizView.classList.remove('hidden');
    els.theoryTitle.textContent = state.sessionTitle;
    startTheoryTimer(mode === 'official');
    openTheoryQuestion(0);
  }
}

function exitActiveSessionToMenu() {
  stopTheoryTimer();
  if (window.AndroidBridge?.onGameExit) {
    window.AndroidBridge.onGameExit();
    return;
  }
  state.sessionType = 'none';
  state.phase = 'menu';
  world.showMenuMode();

  els.theoryQuizView.classList.add('hidden');
  els.hudTop.classList.add('hidden');
  els.junctionPreviewCard.classList.add('hidden');
  els.drivingBar.classList.add('hidden');
  els.quizDock.classList.add('hidden');
  els.resultsOverlay.classList.add('hidden');
  els.appShell.classList.remove('hidden');
  renderProfileAndHistory();
}

/* =========================================================
   Theory Sheet Quiz Flow
   ========================================================= */
function openTheoryQuestion(idx) {
  state.currentIndex = idx;
  state.answeredCurrent = false;
  state.phase = 'question';

  const q = state.deck[idx];
  const total = state.deck.length;
  const passThreshold = state.mode === 'official' ? 27 : Math.ceil(total * 0.9);
  const progressPct = Math.round(((idx + 1) / total) * 100);

  els.theoryProgressFill.style.width = `${progressPct}%`;
  els.tCategory.textContent = CATEGORY_LABELS[q.category] || 'آیین‌نامه';
  els.tNumber.textContent = `سوال ${toFa(idx + 1)} از ${toFa(total)}`;
  els.tPassHint.textContent = `حد نصاب: ${toFa(passThreshold)} از ${toFa(total)}`;
  els.tQuestionText.textContent = q.question;
  els.tCorrectCount.textContent = toFa(state.correctCount);
  els.tWrongCount.textContent = toFa(state.wrongCount);
  els.tFeedback.classList.add('hidden');
  els.btnTheoryNext.disabled = true;
  els.btnTheoryNext.textContent = idx >= total - 1 ? 'مشاهده کارنامه آزمون' : 'سوال بعدی';

  // Render Sign or Intersection Schematic
  els.tSignCanvas.classList.add('hidden');
  els.tDiagramCanvas.classList.add('hidden');
  if (q.scenarioType === 'sign' && q.sceneConfig?.signKey) {
    const srcCanvas = getSignCanvas(q.sceneConfig.signKey);
    if (srcCanvas) {
      const ctx = els.tSignCanvas.getContext('2d');
      ctx.clearRect(0, 0, els.tSignCanvas.width, els.tSignCanvas.height);
      ctx.drawImage(srcCanvas, 0, 0, els.tSignCanvas.width, els.tSignCanvas.height);
      els.tSignCanvas.classList.remove('hidden');
      els.tVisualWrap.classList.remove('hidden');
    } else {
      els.tVisualWrap.classList.add('hidden');
    }
  } else if (
    q.scenarioType === 'intersection' ||
    q.scenarioType === 'roundabout' ||
    q.scenarioType === 'traffic_light'
  ) {
    renderQuestionDiagram(els.tDiagramCanvas, q);
    els.tDiagramCanvas.classList.remove('hidden');
    els.tVisualWrap.classList.remove('hidden');
  } else {
    els.tVisualWrap.classList.add('hidden');
  }

  els.tOptions.innerHTML = '';
  q.options.forEach((optText, optIdx) => {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 't-option-btn';
    btn.setAttribute('role', 'radio');
    btn.setAttribute('aria-checked', 'false');

    const numSpan = document.createElement('span');
    numSpan.className = 't-option-num tabular';
    numSpan.textContent = toFa(optIdx + 1);

    const textSpan = document.createElement('span');
    textSpan.className = 't-option-text';
    textSpan.textContent = optText;

    const stateSpan = document.createElement('span');
    stateSpan.className = 't-option-state';

    btn.append(numSpan, textSpan, stateSpan);
    btn.addEventListener('click', () => handleTheoryAnswer(optIdx));
    els.tOptions.appendChild(btn);
  });
}

function handleTheoryAnswer(selectedIdx) {
  if (state.answeredCurrent || state.phase !== 'question' || state.sessionType !== 'sheet') return;
  state.answeredCurrent = true;
  state.phase = 'feedback';

  const q = state.deck[state.currentIndex];
  const isCorrect = selectedIdx === q.correctIndex;

  if (isCorrect) {
    state.correctCount += 1;
    sfx.playCorrect();
  } else {
    state.wrongCount += 1;
    sfx.playWrong();
    state.mistakes.push({
      question: q.question,
      chosen: q.options[selectedIdx],
      correct: q.options[q.correctIndex],
      explanation: q.explanation,
    });
  }

  els.tCorrectCount.textContent = toFa(state.correctCount);
  els.tWrongCount.textContent = toFa(state.wrongCount);

  const optionButtons = els.tOptions.querySelectorAll('.t-option-btn');
  optionButtons.forEach((btn, idx) => {
    btn.disabled = true;
    const stateBadge = btn.querySelector('.t-option-state');
    if (idx === q.correctIndex) {
      btn.classList.add('is-correct');
      btn.setAttribute('aria-checked', idx === selectedIdx ? 'true' : 'false');
      stateBadge.innerHTML =
        '<svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true"><path d="M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"/></svg><span>صحیح</span>';
    } else if (idx === selectedIdx && !isCorrect) {
      btn.classList.add('is-wrong');
      btn.setAttribute('aria-checked', 'true');
      stateBadge.innerHTML =
        '<svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true"><path d="M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z"/></svg><span>انتخاب شما</span>';
    } else {
      btn.classList.add('is-dimmed');
    }
  });

  els.tFeedbackVerdict.textContent = isCorrect
    ? 'پاسخ صحیح است'
    : `پاسخ نادرست — گزینه ${toFa(q.correctIndex + 1)} صحیح است`;
  els.tFeedbackVerdict.className = `feedback-verdict ${isCorrect ? 'text-ok' : 'text-err'}`;
  els.tFeedbackExp.textContent = q.explanation;
  els.tFeedback.classList.remove('hidden');
  els.btnTheoryNext.disabled = false;
}

function advanceTheoryQuiz() {
  if (state.phase !== 'feedback' || state.sessionType !== 'sheet') return;
  if (state.currentIndex >= state.deck.length - 1) {
    showResults();
  } else {
    openTheoryQuestion(state.currentIndex + 1);
  }
}

/* =========================================================
   3D / 2D Driving Game Flow
   ========================================================= */
function updateDriveHud() {
  const total = state.deck.length || 30;
  const shownNum = Math.min(state.currentIndex + 1, total);
  els.hudProgress.textContent = `${toFa(shownNum)} / ${toFa(total)}`;
  els.hudCorrect.textContent = toFa(state.correctCount);
  els.hudWrong.textContent = toFa(state.wrongCount);
}

function openDriveQuestion(idx) {
  state.currentIndex = idx;
  state.answeredCurrent = false;
  state.phase = 'question';

  const q = state.deck[idx];
  const total = state.deck.length;
  const passThreshold = state.mode === 'official' ? 27 : Math.ceil(total * 0.9);

  sfx.playEncounter();
  updateDriveHud();

  els.drivingBar.classList.add('hidden');
  els.qFeedback.classList.add('hidden');
  els.quizDock.classList.remove('hidden');

  els.qCategory.textContent = CATEGORY_LABELS[q.category] || 'آیین‌نامه';
  els.qNumber.textContent = `سوال ${toFa(idx + 1)} از ${toFa(total)}`;
  els.qPassHint.textContent = `حد نصاب: ${toFa(passThreshold)} از ${toFa(total)}`;
  els.qText.textContent = q.question;

  if (q.scenarioType === 'sign' && q.sceneConfig?.signKey) {
    const srcCanvas = getSignCanvas(q.sceneConfig.signKey);
    const ctx = els.qSignPreview.getContext('2d');
    ctx.clearRect(0, 0, els.qSignPreview.width, els.qSignPreview.height);
    if (srcCanvas) {
      ctx.drawImage(srcCanvas, 0, 0, els.qSignPreview.width, els.qSignPreview.height);
    }
    els.qSignWrap.classList.remove('hidden');
  } else {
    els.qSignWrap.classList.add('hidden');
  }

  const showPreview =
    q.scenarioType === 'intersection' ||
    q.scenarioType === 'roundabout' ||
    q.scenarioType === 'traffic_light';
  if (showPreview) {
    els.jpTitle.textContent =
      q.scenarioType === 'roundabout'
        ? 'نمای بالا از میدان'
        : q.scenarioType === 'traffic_light'
          ? 'نمای بالا از تقاطع چراغ‌دار'
          : q.sceneConfig?.tram
            ? 'نمای بالا از تقاطع ریل'
            : 'نمای بالا از تقاطع';
    els.jpLegend?.classList.toggle('hidden', !!q.sceneConfig?.hidePlayerLabel);
    const useStaticDiagram =
      q.scenarioType === 'intersection' ||
      q.scenarioType === 'roundabout' ||
      (q.scenarioType === 'traffic_light' && q.sceneConfig?.arrowRight != null);
    els.junctionPreviewCard.classList.remove('hidden');
    if (useStaticDiagram) {
      els.junctionPreviewCanvas.dataset.mode = 'diagram';
      renderQuestionDiagram(els.junctionPreviewCanvas, q);
    } else {
      els.junctionPreviewCanvas.dataset.mode = 'live';
      world.renderJunctionPreview(els.junctionPreviewCanvas, 0);
    }
  } else {
    els.junctionPreviewCard.classList.add('hidden');
  }

  els.qOptions.innerHTML = '';
  q.options.forEach((optText, optIdx) => {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'option-btn';
    btn.setAttribute('role', 'radio');
    btn.setAttribute('aria-checked', 'false');

    const numSpan = document.createElement('span');
    numSpan.className = 'option-num tabular';
    numSpan.textContent = toFa(optIdx + 1);

    const textSpan = document.createElement('span');
    textSpan.className = 'option-text';
    textSpan.textContent = optText;

    const stateSpan = document.createElement('span');
    stateSpan.className = 'option-state';

    btn.append(numSpan, textSpan, stateSpan);
    btn.addEventListener('click', () => handleDriveAnswer(optIdx));
    els.qOptions.appendChild(btn);
  });
}

function handleDriveAnswer(selectedIdx) {
  if (state.answeredCurrent || state.phase !== 'question' || state.sessionType !== 'drive') return;
  state.answeredCurrent = true;
  state.phase = 'feedback';

  const q = state.deck[state.currentIndex];
  const isCorrect = selectedIdx === q.correctIndex;
  if (!els.junctionPreviewCard.classList.contains('hidden')) {
    els.junctionPreviewCanvas.dataset.mode = 'live';
  }

  if (isCorrect) {
    state.correctCount += 1;
    sfx.playCorrect();
  } else {
    state.wrongCount += 1;
    sfx.playWrong();
    state.mistakes.push({
      question: q.question,
      chosen: q.options[selectedIdx],
      correct: q.options[q.correctIndex],
      explanation: q.explanation,
    });
  }

  updateDriveHud();

  const optionButtons = els.qOptions.querySelectorAll('.option-btn');
  optionButtons.forEach((btn, idx) => {
    btn.disabled = true;
    const stateBadge = btn.querySelector('.option-state');
    if (idx === q.correctIndex) {
      btn.classList.add('is-correct');
      btn.setAttribute('aria-checked', idx === selectedIdx ? 'true' : 'false');
      stateBadge.innerHTML =
        '<svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true"><path d="M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"/></svg><span>صحیح</span>';
    } else if (idx === selectedIdx && !isCorrect) {
      btn.classList.add('is-wrong');
      btn.setAttribute('aria-checked', 'true');
      stateBadge.innerHTML =
        '<svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true"><path d="M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z"/></svg><span>انتخاب شما</span>';
    } else {
      btn.classList.add('is-dimmed');
    }
  });

  els.feedbackVerdict.textContent = isCorrect
    ? 'پاسخ صحیح است'
    : `پاسخ نادرست — گزینه ${toFa(q.correctIndex + 1)} صحیح است`;
  els.feedbackVerdict.className = `feedback-verdict ${isCorrect ? 'text-ok' : 'text-err'}`;
  els.feedbackExplanation.textContent = q.explanation;

  const isLast = state.currentIndex >= state.deck.length - 1;
  els.btnNext.textContent = isLast ? 'مشاهده کارنامه آزمون' : 'ادامه رانندگی';
  els.qFeedback.classList.remove('hidden');
}

function continueDriving() {
  if (state.phase !== 'feedback' || state.sessionType !== 'drive') return;

  if (state.currentIndex >= state.deck.length - 1) {
    showResults();
    return;
  }

  state.phase = 'driving';
  els.quizDock.classList.add('hidden');
  els.junctionPreviewCard.classList.add('hidden');
  els.drivingBar.classList.remove('hidden');
  els.drivingStatusText.textContent = `در حال رانندگی به سمت سوال ${toFa(state.currentIndex + 2)} از ${toFa(state.deck.length)}...`;
  world.resumeAfterAnswer();
}

/* =========================================================
   Results Screen
   ========================================================= */
function showResults() {
  stopTheoryTimer();
  const prevDelivery = state.sessionType;
  state.phase = 'results';
  if (prevDelivery === 'drive') {
    world.showResultsMode();
  }

  const total = state.deck.length || 1;
  const passThreshold = state.mode === 'official' ? 27 : Math.ceil(total * 0.9);
  const passed = state.correctCount >= passThreshold;
  const percent = Math.round((state.correctCount / total) * 100);

  if (passed) sfx.playPass();

  const resultPayload = {
    title: state.sessionTitle,
    mode: state.mode,
    category: state.categoryFilter,
    delivery: prevDelivery,
    correct: state.correctCount,
    total,
    passed,
    mistakes: state.mistakes,
    timestamp: Date.now(),
  };

  if (window.AndroidBridge?.onGameCompleted) {
    window.AndroidBridge.onGameCompleted(JSON.stringify(resultPayload));
    return;
  }

  saveHistoryEntry({
    title: state.sessionTitle,
    mode: state.mode,
    category: state.categoryFilter,
    delivery: prevDelivery,
    correct: state.correctCount,
    total,
    passed,
    timestamp: resultPayload.timestamp,
  });

  els.theoryQuizView.classList.add('hidden');
  els.hudTop.classList.add('hidden');
  els.junctionPreviewCard.classList.add('hidden');
  els.drivingBar.classList.add('hidden');
  els.quizDock.classList.add('hidden');
  els.resultsOverlay.classList.remove('hidden');

  els.resModeTag.textContent = state.sessionTitle;
  els.resVerdictTag.textContent = passed ? 'قبول شده' : 'مردود';
  els.resVerdictTag.className = `corner-tag-status ${passed ? 'status-ok' : 'status-err'}`;
  els.resTitle.textContent = passed
    ? 'تبریک! در آزمون آیین‌نامه قبول شدید'
    : 'نیاز به تمرین بیشتر دارید';
  els.resSubtitle.textContent = passed
    ? `شما با کسب ${toFa(state.correctCount)} پاسخ صحیح از ${toFa(total)} سوال، حد نصاب قبولی (${toFa(passThreshold)}) را به دست آوردید.`
    : `برای قبولی در این بخش حداقل به ${toFa(passThreshold)} پاسخ صحیح نیاز بود. اشتباهات خود را مرور کنید و دوباره امتحان دهید.`;

  els.resScore.textContent = `${toFa(state.correctCount)} / ${toFa(total)}`;
  els.resCorrect.textContent = toFa(state.correctCount);
  els.resWrong.textContent = toFa(state.wrongCount);
  els.resPercent.textContent = `${toFa(percent)}٪`;

  els.reviewList.innerHTML = '';
  if (state.mistakes.length === 0) {
    els.reviewHeading.textContent = 'عملکرد بدون خطا';
    const emptyMsg = document.createElement('div');
    emptyMsg.className = 'review-item';
    emptyMsg.textContent = 'آفرین! به تمام سوالات این آزمون پاسخ صحیح دادید.';
    els.reviewList.appendChild(emptyMsg);
  } else {
    els.reviewHeading.textContent = `مرور اشتباهات (${toFa(state.mistakes.length)} مورد)`;
    state.mistakes.forEach((m, i) => {
      const item = document.createElement('div');
      item.className = 'review-item';

      const qEl = document.createElement('div');
      qEl.className = 'review-q';
      qEl.textContent = `${toFa(i + 1)}. ${m.question}`;

      const ansEl = document.createElement('div');
      ansEl.className = 'review-answers';
      ansEl.innerHTML = `
        <span class="text-err">انتخاب شما: ${m.chosen}</span>
        <span class="text-ok">پاسخ صحیح: ${m.correct}</span>
      `;

      const expEl = document.createElement('div');
      expEl.className = 'review-exp';
      expEl.textContent = m.explanation;

      item.append(qEl, ansEl, expEl);
      els.reviewList.appendChild(item);
    });
  }
}

/* =========================================================
   Event Listeners & Bindings
   ========================================================= */
// Bottom Nav Tabs
els.bottomNav.querySelectorAll('.nav-tab').forEach((btn) => {
  btn.addEventListener('click', () => {
    switchTab(btn.dataset.tab);
  });
});

// Exam Style Choice (Sheet vs 3D Drive)
function setExamStyle(style) {
  state.examStyle = style;
  const isSheet = style === 'sheet';
  els.btnExamStyleSheet.classList.toggle('is-selected', isSheet);
  els.btnExamStyleSheet.setAttribute('aria-pressed', String(isSheet));
  els.btnExamStyleDrive.classList.toggle('is-selected', !isSheet);
  els.btnExamStyleDrive.setAttribute('aria-pressed', String(!isSheet));
}

els.btnExamStyleSheet.addEventListener('click', () => setExamStyle('sheet'));
els.btnExamStyleDrive.addEventListener('click', () => setExamStyle('drive'));

els.btnLaunchExam.addEventListener('click', () => {
  startSession({
    mode: 'official',
    categoryFilter: 'all',
    count: 30,
    delivery: state.examStyle,
    title: state.examStyle === 'drive' ? 'آزمون ۳۰ سوالی در جاده' : 'آزمون ۳۰ سوالی آیین‌نامه',
  });
});

// Render Mode Controls (First Screen & Game Tab)
document.querySelectorAll('button[data-render-mode]').forEach((btn) => {
  btn.addEventListener('click', () => setRenderMode(btn.dataset.renderMode, true));
});

document.querySelectorAll('button[data-game-mode]').forEach((btn) => {
  btn.addEventListener('click', () => {
    const mode = btn.dataset.gameMode;
    const cat = btn.dataset.gameCat || 'all';
    const count = Number(btn.dataset.gameCount) || 10;
    const title =
      mode === 'official'
        ? 'آزمون ۳۰ مرحله‌ای در جاده'
        : cat === 'all'
          ? 'آموزش با بازی (۱۰ چالش)'
          : CATEGORY_LABELS[cat] || 'آموزش با بازی';
    startSession({
      mode,
      categoryFilter: cat,
      count,
      delivery: 'drive',
      title,
    });
  });
});

// Categories Tab Controls
document.querySelectorAll('button[data-cat-count]').forEach((btn) => {
  btn.addEventListener('click', () => {
    state.categoryQuestionCount = Number(btn.dataset.catCount) || 10;
    document.querySelectorAll('button[data-cat-count]').forEach((b) => {
      const active = b === btn;
      b.classList.toggle('is-active', active);
      b.setAttribute('aria-pressed', String(active));
    });
    renderCategoriesGrid();
  });
});

els.signsSearchInput.addEventListener('input', (e) => {
  state.signsSearch = e.target.value || '';
  renderSignsCatalog();
});

document.querySelectorAll('button[data-sign-filter]').forEach((btn) => {
  btn.addEventListener('click', () => {
    state.signsFilter = btn.dataset.signFilter || 'all';
    document.querySelectorAll('button[data-sign-filter]').forEach((b) => {
      const active = b === btn;
      b.classList.toggle('is-active', active);
      b.setAttribute('aria-pressed', String(active));
    });
    renderSignsCatalog();
  });
});

// Profile Tab Controls
els.btnProfileSound.addEventListener('click', toggleMute);
els.btnTopbarSound.addEventListener('click', toggleMute);
els.btnMute.addEventListener('click', toggleMute);

els.btnProfileRender.addEventListener('click', () => {
  setRenderMode(state.renderMode === '3d' ? '2d' : '3d', true);
});

els.btnProfileClear.addEventListener('click', clearHistory);

// Quiz Controls
els.btnTheoryExit.addEventListener('click', exitActiveSessionToMenu);
els.btnTheoryNext.addEventListener('click', advanceTheoryQuiz);
els.btnDriveExit.addEventListener('click', exitActiveSessionToMenu);
els.btnNext.addEventListener('click', continueDriving);

// Results Controls
els.btnResClose.addEventListener('click', exitActiveSessionToMenu);
els.btnBackMenu.addEventListener('click', exitActiveSessionToMenu);
els.btnRetry.addEventListener('click', () => {
  if (state.lastConfig) {
    startSession(state.lastConfig);
  } else {
    startSession({ mode: 'official', categoryFilter: 'all', count: 30, delivery: 'sheet' });
  }
});

// Driving Boost Hold Control
function bindHoldControl(el, onDown, onUp) {
  el.addEventListener('pointerdown', (e) => {
    e.preventDefault();
    onDown();
  });
  const end = () => onUp();
  el.addEventListener('pointerup', end);
  el.addEventListener('pointerleave', end);
  el.addEventListener('pointercancel', end);
}

bindHoldControl(
  els.btnBoost,
  () => world.setBoost(true),
  () => world.setBoost(false),
);

// Keyboard Shortcuts
window.addEventListener('keydown', (e) => {
  if (e.target && (e.target.tagName === 'INPUT' || e.target.tagName === 'TEXTAREA')) {
    return;
  }

  if (e.key === 'm' || e.key === 'M') {
    toggleMute();
    return;
  }

  if (state.sessionType === 'drive') {
    if (state.phase === 'driving') {
      if (e.code === 'Space' || e.key === 'ArrowUp' || e.key === 'w' || e.key === 'W') {
        e.preventDefault();
        world.setBoost(true);
      }
    } else if (state.phase === 'question') {
      const keyMap = { '1': 0, '2': 1, '3': 2, '4': 3, '۱': 0, '۲': 1, '۳': 2, '۴': 3 };
      if (e.key in keyMap) handleDriveAnswer(keyMap[e.key]);
    } else if (state.phase === 'feedback') {
      if (e.key === 'Enter' || e.code === 'Space') {
        e.preventDefault();
        continueDriving();
      }
    }
  } else if (state.sessionType === 'sheet') {
    if (state.phase === 'question') {
      const keyMap = { '1': 0, '2': 1, '3': 2, '4': 3, '۱': 0, '۲': 1, '۳': 2, '۴': 3 };
      if (e.key in keyMap) handleTheoryAnswer(keyMap[e.key]);
    } else if (state.phase === 'feedback') {
      if (e.key === 'Enter' || e.code === 'Space') {
        e.preventDefault();
        advanceTheoryQuiz();
      }
    }
  }
});

window.addEventListener('keyup', (e) => {
  if (e.code === 'Space' || e.key === 'ArrowUp' || e.key === 'w' || e.key === 'W') {
    world.setBoost(false);
  }
});

// Prevent selection/context menu inside WebView (except text inputs)
['contextmenu', 'copy', 'cut', 'selectstart', 'dragstart'].forEach((evt) => {
  document.addEventListener(evt, (e) => {
    if (e.target?.tagName === 'INPUT') return;
    e.preventDefault();
  });
});

// Material Ripple
const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
if (!prefersReducedMotion) {
  document.addEventListener('pointerdown', (e) => {
    const btn = e.target?.closest?.('button');
    if (!btn || btn.disabled) return;
    const rect = btn.getBoundingClientRect();
    const size = Math.max(rect.width, rect.height);
    const ripple = document.createElement('span');
    ripple.className = 'md-ripple';
    ripple.style.width = `${size}px`;
    ripple.style.height = `${size}px`;
    ripple.style.left = `${e.clientX - rect.left - size / 2}px`;
    ripple.style.top = `${e.clientY - rect.top - size / 2}px`;
    btn.appendChild(ripple);
    window.setTimeout(() => ripple.remove(), 450);
  });
}

// Initialize UI (or autostart directly when embedded inside Android WebView assets)
const urlParams = new URLSearchParams(window.location.search);
if (urlParams.get('webview') === '1' && urlParams.get('autostart') === '1') {
  const wMode = urlParams.get('mode') === 'official' ? 'official' : 'practice';
  const wCat = urlParams.get('category') || 'all';
  const wCount = Number(urlParams.get('count')) || (wMode === 'official' ? 30 : 10);
  const wRender = urlParams.get('render') === '2d' ? '2d' : '3d';
  const wTitle = urlParams.get('title') || '';
  if (urlParams.get('muted') === '1' && !state.muted) {
    toggleMute();
  }
  setRenderMode(wRender, false);
  startSession({
    mode: wMode,
    categoryFilter: wCat,
    count: wCount,
    delivery: 'drive',
    title: wTitle,
  });
  requestAnimationFrame(() => {
    requestAnimationFrame(() => {
      window.AndroidBridge?.onGameReady?.();
    });
  });
} else {
  switchTab('exam');
  renderCategoriesGrid();
  renderProfileAndHistory();
}
