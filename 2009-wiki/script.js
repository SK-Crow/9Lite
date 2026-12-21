/* 9Lite Wiki interactions: article previews, site search, tool dialogs, sidebar, page filters. */
(function () {
  'use strict';

  const articles = window.WIKI_ARTICLES || {};
  const searchManifest = window.WIKI_SEARCH_MANIFEST || null;
  const siteIndex = searchManifest && Array.isArray(searchManifest.entries)
    ? searchManifest.entries
    : (Array.isArray(window.WIKI_SEARCH_INDEX) ? window.WIKI_SEARCH_INDEX : []);
  const pageMeta = window.WIKI_PAGE_META || {};
  const pageList = Array.isArray(window.WIKI_PAGE_LIST) ? window.WIKI_PAGE_LIST : Object.keys(pageMeta);
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  const dialog = $('#article-dialog');
  const dialogArt = $('#dialog-art');
  const dialogImage = $('#dialog-image');
  const dialogCategory = $('#dialog-category');
  const dialogTitle = $('#dialog-title');
  const dialogSummary = $('#dialog-summary');
  const toolDialog = $('#tool-dialog');
  const toolKicker = $('#tool-kicker');
  const toolTitle = $('#tool-title');
  const toolContent = $('#tool-content');
  const toast = $('#toast');
  const searchInput = $('#wiki-search');
  const searchCategory = $('#search-category');
  const searchResults = $('#search-results');
  const sidebar = $('#sidebar');
  const scrim = $('#sidebar-scrim');
  const menuButton = $('#mobile-menu-btn');
  const mobileSearchButton = $('#mobile-search-btn');
  const recentMore = $('#recent-more');

  const MONTHS = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'
  ];

  /* ---------- Search index ---------- */

  const searchIndex = [];
  const indexed = new Set();
  const byHref = new Map();
  const shardState = new Map();
  const shardSpecs = searchManifest && Array.isArray(searchManifest.shards) ? searchManifest.shards : [];
  let pendingShards = 0;

  function addSearchEntry(entry) {
    if (!entry || !entry.title) return;
    const id = entry.id || '';
    const href = entry.href || (id ? id + '.html' : '');
    if (!href || indexed.has(href)) return;
    indexed.add(href);
    const headings = Array.isArray(entry.headings) ? entry.headings.join(' ') : (entry.headings || '');
    const text = entry.text || '';
    const summary = entry.summary || text;
    const category = entry.category || 'Page';
    const title = entry.title;
    const keywords = String(entry.keywords || (category + ' ' + headings));
    const item = {
      id: id,
      href: href,
      title: title,
      category: category,
      summary: summary,
      text: text,
      shard: entry.shard || '',
      keywords: keywords,
      headings: headings,
      titleLower: title.toLowerCase(),
      categoryLower: category.toLowerCase(),
      keywordsLower: keywords.toLowerCase(),
      headingsLower: headings.toLowerCase(),
      haystack: [title, category, headings, keywords, text, summary].join(' ').toLowerCase()
    };
    searchIndex.push(item);
    byHref.set(href, item);
  }

  siteIndex.forEach(addSearchEntry);
  Object.entries(articles).forEach(([id, article]) => {
    if (!article || !article.title) return;
    addSearchEntry({
      id: id,
      href: article.href || (id + '.html'),
      title: article.title,
      category: article.category || 'Page',
      summary: article.summary || '',
      text: '',
      keywords: article.keywords || '',
      headings: ''
    });
  });

  function applyShardFile(file) {
    const spec = shardSpecs.find((shard) => shard.file === file);
    if (!spec) return;
    const rows = (window.WIKI_SEARCH_SHARD && window.WIKI_SEARCH_SHARD[spec.category]) || {};
    Object.keys(rows).forEach((href) => {
      const item = byHref.get(href);
      if (!item) return;
      item.text = rows[href] || '';
      item.haystack = [item.title, item.category, item.headings, item.keywords, item.text, item.summary].join(' ').toLowerCase();
    });
  }

  function ensureShards(category) {
    if (!shardSpecs.length) return false;
    let waiting = false;
    shardSpecs.forEach((spec) => {
      if (category && spec.category !== category) return;
      const file = spec.file;
      const state = shardState.get(file);
      if (state === 'loaded') return;
      waiting = true;
      if (state === 'loading') return;
      shardState.set(file, 'loading');
      pendingShards += 1;
      const script = document.createElement('script');
      script.src = 'assets/' + file + '?v=' + encodeURIComponent(searchManifest.version || '1');
      script.async = true;
      const finish = (ok) => {
        shardState.set(file, 'loaded');
        if (ok) applyShardFile(file);
        pendingShards = Math.max(0, pendingShards - 1);
        if (pendingShards === 0 && searchInput && searchInput.value.trim()) renderSearch();
      };
      script.onload = () => finish(true);
      script.onerror = () => finish(false);
      document.head.appendChild(script);
    });
    return waiting || pendingShards > 0;
  }

  const randomPool = pageList.filter((href) => href && href !== 'index.html' && href !== 'special-pages.html' && href !== '404.html');
  if (!randomPool.length) {
    Object.keys(articles).forEach((id) => {
      const href = articles[id].href || (id + '.html');
      if (href !== 'index.html' && href !== 'special-pages.html' && href !== '404.html' && !randomPool.includes(href)) randomPool.push(href);
    });
  }

  let toastTimer = null;
  let activeResult = -1;
  let currentResults = [];

  function showToast(message) {
    if (!toast) return;
    toast.textContent = message;
    toast.classList.add('is-visible');
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => toast.classList.remove('is-visible'), 2800);
  }

  function openArticle(id) {
    const article = articles[id];
    if (!article) {
      showToast('That page is not ready yet.');
      return;
    }
    if (article.href) {
      window.location.href = article.href;
      return;
    }
    if (!dialog) return;
    dialogCategory.textContent = article.category;
    dialogTitle.textContent = article.title;
    dialogSummary.textContent = article.summary;
    if (article.image) {
      dialogImage.src = article.image;
      dialogImage.alt = article.alt || article.title;
      dialogArt.hidden = false;
    } else {
      dialogImage.removeAttribute('src');
      dialogImage.alt = '';
      dialogArt.hidden = true;
    }
    if (!dialog.open) dialog.showModal();
    dialog.querySelector('.dialog-close').focus();
  }

  function openRandomArticle() {
    if (!randomPool.length) return;
    const pick = randomPool[Math.floor(Math.random() * randomPool.length)];
    window.location.href = pick;
  }

  function copyPermalink() {
    const url = window.location.href.split('#')[0];
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(url).then(
        () => showToast('Permanent link copied to clipboard.'),
        () => showToast('Copy the page URL from the address bar.')
      );
    } else {
      showToast('Copy the page URL from the address bar.');
    }
  }

  /* ---------- Sidebar (mobile off-canvas) ---------- */

  function openSidebar() {
    sidebar.classList.add('is-open');
    scrim.classList.add('is-visible');
    document.body.classList.add('sidebar-open');
    menuButton.setAttribute('aria-expanded', 'true');
    menuButton.setAttribute('aria-label', 'Close wiki navigation');
  }

  function closeSidebar() {
    if (!sidebar) return;
    sidebar.classList.remove('is-open');
    if (scrim) scrim.classList.remove('is-visible');
    document.body.classList.remove('sidebar-open');
    if (menuButton) {
      menuButton.setAttribute('aria-expanded', 'false');
      menuButton.setAttribute('aria-label', 'Open wiki navigation');
    }
  }

  if (menuButton) {
    menuButton.addEventListener('click', () => {
      if (sidebar.classList.contains('is-open')) closeSidebar();
      else openSidebar();
    });
  }

  if (mobileSearchButton && searchInput) {
    mobileSearchButton.addEventListener('click', () => {
      closeSidebar();
      searchInput.scrollIntoView({ block: 'center', behavior: 'smooth' });
      window.setTimeout(() => searchInput.focus(), 200);
    });
  }

  const desktopQuery = window.matchMedia('(min-width: 861px)');
  if (desktopQuery.addEventListener) {
    desktopQuery.addEventListener('change', (event) => {
      if (event.matches) closeSidebar();
    });
  }

  /* ---------- Recent changes "Show more" ---------- */

  if (recentMore) {
    recentMore.addEventListener('click', () => {
      const extras = $$('.recent-extra');
      if (!extras.length) return;
      const expand = extras[0].hidden;
      extras.forEach((item) => { item.hidden = !expand; });
      recentMore.textContent = expand ? 'Show less' : 'Show more...';
      recentMore.setAttribute('aria-expanded', String(expand));
    });
  }

  /* ---------- Search ---------- */

  function closeSearch() {
    if (!searchResults || !searchInput) return;
    searchResults.hidden = true;
    searchResults.innerHTML = '';
    searchInput.setAttribute('aria-expanded', 'false');
    activeResult = -1;
    currentResults = [];
  }

  function updateActiveResult(index) {
    const links = $$('.search-result', searchResults);
    if (!links.length) return;
    activeResult = (index + links.length) % links.length;
    links.forEach((link, i) => {
      const active = i === activeResult;
      link.classList.toggle('is-active', active);
      if (active) {
        link.setAttribute('aria-selected', 'true');
        link.scrollIntoView({ block: 'nearest' });
      } else {
        link.removeAttribute('aria-selected');
      }
    });
  }

  function makeSnippet(item, tokens) {
    const summary = (item.summary || '').replace(/\s+/g, ' ').trim();
    const text = (item.text || '').replace(/\s+/g, ' ').trim();
    const hasToken = (value) => {
      const lower = value.toLowerCase();
      return tokens.some((token) => lower.includes(token));
    };
    let base = summary && hasToken(summary) ? summary : (text && hasToken(text) ? text : (summary || text));
    if (!base) return '';
    if (!text && !summary) return '';
    if (base.length <= 110) return base;
    const lower = base.toLowerCase();
    let hit = -1;
    tokens.forEach((token) => {
      const index = lower.indexOf(token);
      if (index !== -1 && (hit === -1 || index < hit)) hit = index;
    });
    let start = hit === -1 ? 0 : Math.max(0, hit - 30);
    const end = Math.min(base.length, start + 110);
    let snippet = base.slice(start, end).trim();
    if (start > 0) snippet = '…' + snippet;
    if (end < base.length) snippet = snippet + '…';
    return snippet;
  }

  function renderSearch() {
    if (!searchInput || !searchResults) return;
    const raw = searchInput.value.trim().toLowerCase();
    const categoryFilter = searchCategory ? searchCategory.value : '';
    searchResults.innerHTML = '';
    currentResults = [];
    activeResult = -1;

    if (!raw) {
      closeSearch();
      return;
    }

    const loadingShards = ensureShards(categoryFilter);
    const tokens = raw.split(/\s+/).filter(Boolean);
    currentResults = searchIndex
      .filter((item) => !categoryFilter || item.category === categoryFilter)
      .filter((item) => tokens.every((token) => item.haystack.includes(token)))
      .map((item) => {
        const title = item.titleLower;
        let score = 0;
        if (title === raw) score += 400;
        else if (title.startsWith(raw)) score += 240;
        else if (title.includes(raw)) score += 160;
        if (tokens.every((token) => title.includes(token))) score += 60;
        if (tokens.every((token) => item.headingsLower.includes(token))) score += 40;
        if (tokens.every((token) => item.keywordsLower.includes(token))) score += 25;
        if (tokens.every((token) => (item.text + ' ' + item.summary).toLowerCase().includes(token))) score += 10;
        if (item.categoryLower.includes(raw)) score += 5;
        return Object.assign({ score: score }, item);
      })
      .sort((a, b) => b.score - a.score || a.title.localeCompare(b.title))
      .slice(0, 10);

    if (!currentResults.length) {
      const empty = document.createElement('div');
      empty.className = 'search-empty';
      if (loadingShards) {
        empty.textContent = 'Searching all pages…';
      } else {
        const strong = document.createElement('strong');
        strong.textContent = 'No pages found. ';
        empty.appendChild(strong);
        empty.appendChild(document.createTextNode('Try "Barrows", "Summoning" or "quests".'));
      }
      searchResults.appendChild(empty);
    } else {
      currentResults.forEach((item, index) => {
        const link = document.createElement('a');
        link.className = 'search-result';
        link.setAttribute('role', 'option');
        link.href = item.href;
        link.dataset.article = item.id;

        const category = document.createElement('span');
        category.className = 'r-cat';
        category.textContent = item.category;

        const title = document.createElement('strong');
        title.textContent = item.title;

        const summary = document.createElement('span');
        summary.className = 'r-summary';
        summary.textContent = makeSnippet(item, tokens);

        link.append(category, title, summary);
        link.addEventListener('mouseenter', () => updateActiveResult(index));
        searchResults.appendChild(link);
      });
      updateActiveResult(0);
    }

    if (loadingShards) {
      const note = document.createElement('div');
      note.className = 'search-empty search-loading';
      note.textContent = 'Loading full page text…';
      searchResults.appendChild(note);
    }

    searchResults.hidden = false;
    searchInput.setAttribute('aria-expanded', 'true');
  }

  if (searchInput && searchResults) {
    searchInput.addEventListener('input', renderSearch);
    searchInput.addEventListener('focus', () => {
      if (searchInput.value.trim()) renderSearch();
    });
    searchInput.addEventListener('keydown', (event) => {
      if (event.key === 'ArrowDown') {
        if (searchResults.hidden) return;
        event.preventDefault();
        updateActiveResult(activeResult + 1);
      } else if (event.key === 'ArrowUp') {
        if (searchResults.hidden) return;
        event.preventDefault();
        updateActiveResult(activeResult - 1);
      } else if (event.key === 'Enter') {
        if (!searchResults.hidden && currentResults.length) {
          event.preventDefault();
          const pick = currentResults[activeResult >= 0 ? activeResult : 0];
          closeSearch();
          if (pick.href) window.location.href = pick.href;
          else openArticle(pick.id);
        }
      } else if (event.key === 'Escape') {
        closeSearch();
        searchInput.blur();
      }
    });

    searchResults.addEventListener('click', (event) => {
      const link = event.target.closest('a.search-result');
      if (link) closeSearch();
    });

    if (searchCategory) {
      searchCategory.addEventListener('change', () => {
        if (searchInput.value.trim()) renderSearch();
        else closeSearch();
      });
    }

    let initialQuery = '';
    try {
      initialQuery = new URLSearchParams(window.location.search).get('q') || '';
    } catch (error) {
      initialQuery = '';
    }
    if (initialQuery.trim()) {
      searchInput.value = initialQuery;
      renderSearch();
    }
  }

  /* ---------- Wiki tools (What links here, Related changes, Page information) ---------- */

  function currentPageKey() {
    const parts = window.location.pathname.split('/');
    const last = parts[parts.length - 1] || '';
    return last.endsWith('.html') ? last : 'index.html';
  }

  function formatDate(value) {
    if (!value) return '';
    const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(String(value));
    if (!match) return String(value);
    const month = MONTHS[Number(match[2]) - 1];
    if (!month) return String(value);
    return Number(match[3]) + ' ' + month + ' ' + match[1];
  }

  function pageTitle(href) {
    const meta = pageMeta[href];
    if (meta && meta.title) return meta.title;
    const slug = href.replace(/\.html$/, '');
    const article = articles[slug];
    return article && article.title ? article.title : href;
  }

  function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = text;
    return node;
  }

  function closeToolDialog() {
    if (toolDialog && toolDialog.open) toolDialog.close();
  }

  function fillLinksHere(meta) {
    const intro = el('p', '', 'Pages that link to ' + meta.title + '.');
    toolContent.appendChild(intro);
    const links = Array.isArray(meta.linksIn) ? meta.linksIn.slice() : [];
    if (!links.length) {
      toolContent.appendChild(el('p', 'tool-empty', 'No other page links here yet.'));
      return;
    }
    links.sort((a, b) => pageTitle(a).localeCompare(pageTitle(b)));
    const list = el('ul', 'tool-list');
    links.forEach((href) => {
      const item = el('li', 'tool-row');
      const link = el('a', '', pageTitle(href));
      link.href = href;
      const kind = el('span', 'tool-meta', (pageMeta[href] && pageMeta[href].category) || '');
      item.append(link, kind);
      list.appendChild(item);
    });
    toolContent.appendChild(list);
  }

  function fillRelatedChanges(meta, key) {
    const seen = new Set();
    const rows = [];
    const add = (href) => {
      if (!href || href === key || seen.has(href)) return;
      if (!pageMeta[href]) return;
      seen.add(href);
      rows.push({ href: href, meta: pageMeta[href] });
    };
    (meta.linksIn || []).forEach(add);
    (meta.linksOut || []).forEach(add);
    rows.sort((a, b) => String(b.meta.modified || '').localeCompare(String(a.meta.modified || '')) || String(a.meta.title || '').localeCompare(String(b.meta.title || '')));
    const intro = el('p', '', 'Pages related to ' + meta.title + ', newest first.');
    toolContent.appendChild(intro);
    if (!rows.length) {
      toolContent.appendChild(el('p', 'tool-empty', 'No related changes yet.'));
      return;
    }
    const list = el('ul', 'tool-list');
    rows.slice(0, 12).forEach((row) => {
      const item = el('li', 'tool-row');
      const link = el('a', '', row.meta.title || pageTitle(row.href));
      link.href = row.href;
      const time = el('time', 'tool-meta', formatDate(row.meta.modified));
      if (row.meta.modified) time.setAttribute('datetime', row.meta.modified);
      item.append(link, time);
      list.appendChild(item);
    });
    toolContent.appendChild(list);
  }

  function fillPageInfo(meta) {
    const facts = el('dl', 'tool-facts');
    const rows = [
      ['Title', meta.title || ''],
      ['Category', meta.category || 'Page'],
      ['Last modified', formatDate(meta.modified)],
      ['Last verified', formatDate(meta.verified || meta.modified)],
      ['Page size', typeof meta.size === 'number' ? (meta.size / 1024).toFixed(1) + ' KB' : ''],
      ['Links out', ((meta.linksOut || []).length) + ' pages'],
      ['Links in', ((meta.linksIn || []).length) + ' pages'],
      ['Description', meta.description || '']
    ];
    rows.forEach(([label, value]) => {
      const row = el('div');
      row.appendChild(el('dt', '', label));
      row.appendChild(el('dd', '', value));
      facts.appendChild(row);
    });
    toolContent.appendChild(facts);
  }

  function openTool(kind) {
    if (!toolDialog || !toolContent) {
      showToast('That tool is not available on this page.');
      return;
    }
    const key = currentPageKey();
    const meta = pageMeta[key];
    if (!meta) {
      showToast('Page information is not available for this page.');
      return;
    }
    toolContent.innerHTML = '';
    let kicker = 'Wiki tool';
    let title = meta.title || 'Wiki tool';
    if (kind === 'links-here') {
      kicker = 'What links here';
      fillLinksHere(meta);
    } else if (kind === 'related-changes') {
      kicker = 'Related changes';
      fillRelatedChanges(meta, key);
    } else if (kind === 'page-info') {
      kicker = 'Page information';
      fillPageInfo(meta);
    } else {
      return;
    }
    if (toolKicker) toolKicker.textContent = kicker;
    if (toolTitle) toolTitle.textContent = title;
    if (!toolDialog.open) toolDialog.showModal();
    const close = $('#tool-close');
    if (close) close.focus();
  }

  /* ---------- Global click and keyboard handlers ---------- */

  document.addEventListener('click', (event) => {
    const target = event.target;

    if (target.closest('#dialog-close, #dialog-done')) {
      if (dialog && dialog.open) dialog.close();
      return;
    }

    if (target.closest('#tool-close, #tool-done')) {
      closeToolDialog();
      return;
    }

    const toolTrigger = target.closest('[data-tool]');
    if (toolTrigger) {
      event.preventDefault();
      closeSearch();
      closeSidebar();
      openTool(toolTrigger.dataset.tool);
      return;
    }

    const articleTrigger = target.closest('[data-article]');
    if (articleTrigger) {
      if (articleTrigger.tagName === 'A' && articleTrigger.getAttribute('href')) {
        return;
      }
      event.preventDefault();
      closeSearch();
      closeSidebar();
      openArticle(articleTrigger.dataset.article);
      return;
    }

    const toastTrigger = target.closest('[data-toast]');
    if (toastTrigger) {
      event.preventDefault();
      showToast(toastTrigger.dataset.toast);
      return;
    }

    const randomTrigger = target.closest('[data-random]');
    if (randomTrigger) {
      event.preventDefault();
      closeSidebar();
      openRandomArticle();
      return;
    }

    const printTrigger = target.closest('[data-print]');
    if (printTrigger) {
      event.preventDefault();
      closeToolDialog();
      if (dialog && dialog.open) dialog.close();
      window.print();
      return;
    }

    const permalinkTrigger = target.closest('[data-permalink]');
    if (permalinkTrigger) {
      event.preventDefault();
      copyPermalink();
      return;
    }

    if (target.closest('[data-close-sidebar]')) {
      closeSidebar();
      return;
    }

    if (!target.closest('#search-wrap')) closeSearch();
  });

  document.addEventListener('keydown', (event) => {
    const target = event.target;
    const typing = target && (
      target.tagName === 'INPUT' ||
      target.tagName === 'TEXTAREA' ||
      target.isContentEditable
    );
    const isSlash = event.key === '/';
    const isCtrlK = (event.ctrlKey || event.metaKey) && event.key && event.key.toLowerCase() === 'k';

    if (!typing && (isSlash || isCtrlK)) {
      if (!searchInput) return;
      event.preventDefault();
      window.scrollTo({ top: 0, behavior: 'smooth' });
      searchInput.focus();
      searchInput.select();
      return;
    }

    if (event.key === 'Escape') {
      if (searchResults && !searchResults.hidden) closeSearch();
      if (sidebar && sidebar.classList.contains('is-open')) closeSidebar();
    }
  });

  if (dialog) {
    dialog.addEventListener('click', (event) => {
      const rect = dialog.getBoundingClientRect();
      const outside = (
        event.clientX < rect.left ||
        event.clientX > rect.right ||
        event.clientY < rect.top ||
        event.clientY > rect.bottom
      );
      if (outside) dialog.close();
    });
  }

  if (toolDialog) {
    toolDialog.addEventListener('click', (event) => {
      const rect = toolDialog.getBoundingClientRect();
      const outside = (
        event.clientX < rect.left ||
        event.clientX > rect.right ||
        event.clientY < rect.top ||
        event.clientY > rect.bottom
      );
      if (outside) toolDialog.close();
    });
  }

})();

/* Quest list search, status filters and checklist persistence. */
(function () {
  'use strict';

  const table = document.getElementById('quest-table');
  const search = document.getElementById('quest-search');
  const count = document.getElementById('quest-count');

  if (table && search) {
    const rows = Array.from(table.querySelectorAll('tbody tr'));
    const buttons = Array.from(document.querySelectorAll('[data-quest-filter]'));
    let statusFilter = 'all';

    const update = () => {
      const raw = search.value.trim();
      const query = raw.toLowerCase();
      let visible = 0;
      rows.forEach((row) => {
        const matchesStatus = statusFilter === 'all' || row.dataset.questStatus === statusFilter;
        const matchesQuery = !query || row.textContent.toLowerCase().includes(query);
        const show = matchesStatus && matchesQuery;
        row.hidden = !show;
        if (show) visible += 1;
      });
      if (!count) return;
      if (query) {
        count.textContent = 'Showing ' + visible + ' quest' + (visible === 1 ? '' : 's') + ' matching your search.';
      } else if (statusFilter === 'all') {
        count.textContent = 'Showing all ' + rows.length + ' quests.';
      } else if (statusFilter === 'playable') {
        count.textContent = 'Showing ' + visible + ' complete quest' + (visible === 1 ? '' : 's') + '.';
      } else {
        count.textContent = 'Showing ' + visible + ' not complete quest' + (visible === 1 ? '' : 's') + '.';
      }
    };

    buttons.forEach((button) => {
      button.addEventListener('click', () => {
        statusFilter = button.dataset.questFilter;
        buttons.forEach((other) => {
          const on = other === button;
          other.classList.toggle('is-active', on);
          other.setAttribute('aria-pressed', on ? 'true' : 'false');
        });
        update();
      });
    });
    search.addEventListener('input', update);
    update();
  }

  document.querySelectorAll('[data-quest-checklist]').forEach((container) => {
    const boxes = Array.from(container.querySelectorAll('.quest-checklist input[type="checkbox"]'));
    if (!boxes.length) return;
    const key = 'quest-checklist:' + container.dataset.questChecklist;
    let saved = [];
    try {
      saved = JSON.parse(localStorage.getItem(key) || '[]');
    } catch (error) {
      saved = [];
    }
    boxes.forEach((box, index) => {
      box.checked = Array.isArray(saved) && saved.includes(index);
      box.addEventListener('change', () => {
        const checked = [];
        boxes.forEach((other, otherIndex) => {
          if (other.checked) checked.push(otherIndex);
        });
        try {
          localStorage.setItem(key, JSON.stringify(checked));
        } catch (error) {
          /* storage may be disabled; checkboxes still work for this visit */
        }
      });
    });
  });
})();

/* Equipment slot table filters. */
(function () {
  'use strict';

  document.querySelectorAll('[data-equipment-table]').forEach((table) => {
    const key = table.dataset.equipmentTable;
    const input = document.querySelector('[data-equipment-filter="' + key + '"]');
    const count = document.querySelector('[data-equipment-count="' + key + '"]');
    if (!input) return;
    const rows = Array.from(table.querySelectorAll('tbody tr'));
    const noun = table.dataset.equipmentNoun || 'items';
    const rowText = rows.map((row) => row.textContent.toLowerCase());
    const update = () => {
      const query = input.value.trim().toLowerCase();
      let visible = 0;
      rows.forEach((row, index) => {
        const show = !query || rowText[index].includes(query);
        row.hidden = !show;
        if (show) visible += 1;
      });
      if (!count) return;
      if (query) {
        count.textContent = 'Showing ' + visible + ' of ' + rows.length + ' ' + noun + ' matching your filter.';
      } else {
        count.textContent = 'Showing all ' + rows.length + ' ' + noun + '.';
      }
    };
    input.addEventListener('input', update);
    update();
  });
})();
