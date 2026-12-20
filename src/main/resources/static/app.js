(() => {
  const state = { user: null };

  const $ = (id) => document.getElementById(id);
  const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  function showToast(msg, isError = false) {
    const el = $('toast');
    el.textContent = msg;
    el.className = 'toast' + (isError ? ' error' : '');
    setTimeout(() => el.classList.add('hidden'), 4200);
  }

  async function api(url, options = {}) {
    const opts = {
      headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
      ...options
    };
    const res = await fetch(url, opts);
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch { data = text; }
    if (!res.ok) {
      throw new Error((data && data.error) ? data.error : `Request failed (${res.status})`);
    }
    return data;
  }

  function openModal(id) { $(id).classList.remove('hidden'); }
  function closeModal(id) { $(id).classList.add('hidden'); }

  document.querySelectorAll('[data-close]').forEach((btn) => {
    btn.addEventListener('click', () => closeModal(btn.dataset.close));
  });

  function switchAuthTab(mode) {
    const isLogin = mode === 'login';
    $('tabLoginBtn').classList.toggle('active', isLogin);
    $('tabRegisterBtn').classList.toggle('active', !isLogin);
    $('loginForm').classList.toggle('hidden', !isLogin);
    $('registerForm').classList.toggle('hidden', isLogin);
  }

  $('tabLoginBtn').addEventListener('click', () => switchAuthTab('login'));
  $('tabRegisterBtn').addEventListener('click', () => switchAuthTab('register'));
  $('openLoginBtn').addEventListener('click', () => { switchAuthTab('login'); openModal('authModal'); });
  $('openRegisterBtn').addEventListener('click', () => { switchAuthTab('register'); openModal('authModal'); });
  $('heroJoinBtn').addEventListener('click', () => { switchAuthTab('register'); openModal('authModal'); });
  $('heroDemoBtn').addEventListener('click', () => { switchAuthTab('login'); openModal('authModal'); });
  $('closingStartBtn').addEventListener('click', () => { switchAuthTab('login'); openModal('authModal'); });

  document.querySelectorAll('.demo-fill').forEach((btn) => {
    btn.addEventListener('click', () => {
      $('loginEmail').value = btn.dataset.email;
      $('loginPassword').value = 'Seva@2026';
    });
  });

  // Auth handlers
  $('loginForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const user = await api('/api/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email: $('loginEmail').value, password: $('loginPassword').value })
      });
      closeModal('authModal');
      setAuthenticatedUser(user);
      showToast(`Welcome back, ${user.fullName}!`);
    } catch (err) {
      showToast(err.message, true);
    }
  });

  $('registerForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const user = await api('/api/auth/register', {
        method: 'POST',
        body: JSON.stringify({
          fullName: $('regName').value,
          email: $('regEmail').value,
          password: $('regPassword').value,
          role: $('regRole').value,
          area: $('regArea').value,
          bio: $('regBio').value
        })
      });
      closeModal('authModal');
      setAuthenticatedUser(user);
      showToast('Account created! You received 2.00 welcome time credits.');
    } catch (err) {
      showToast(err.message, true);
    }
  });

  async function logout() {
    await api('/api/auth/logout', { method: 'POST' });
    state.user = null;
    renderAuthState();
    showToast('Signed out.');
  }

  function setAuthenticatedUser(user) {
    state.user = user;
    document.querySelectorAll('#workspaceTabs .tab').forEach((t) => t.classList.toggle('active', t.dataset.tab === 'browse'));
    document.querySelectorAll('.tab-panel').forEach((p) => p.classList.toggle('hidden', p.id !== 'tab-browse'));
    renderAuthState();
    loadAllWorkspaceData();
  }

  function renderAuthState() {
    const loggedIn = Boolean(state.user);
    $('landingView').classList.toggle('hidden', loggedIn);
    $('publicNav').classList.toggle('hidden', loggedIn);
    $('appView').classList.toggle('hidden', !loggedIn);

    if (loggedIn) {
      $('navActions').innerHTML = `
        <span class="pill ${state.user.verified ? 'pill-teal' : 'pill-saffron'}">
          ${state.user.verified ? 'Verified' : 'Unverified'}
        </span>
        <button class="btn btn-outline btn-sm" id="logoutBtn">Sign Out</button>
      `;
      $('logoutBtn').addEventListener('click', logout);
      $('wsRoleBadge').textContent = state.user.roleBadge;
      $('wsGreeting').textContent = `Namaste, ${state.user.fullName}`;
      $('wsPermissions').textContent = state.user.permissionsSummary;
      $('coordTabBtn').classList.toggle('hidden', state.user.role !== 'COORDINATOR');
      $('reqArea').value = state.user.area || '';
      const tomorrow = new Date(Date.now() + 86400000).toISOString().split('T')[0];
      $('reqDate').value = tomorrow;
    } else {
      $('navActions').innerHTML = `
        <button class="btn btn-outline" id="openLoginBtn2">Sign In</button>
        <button class="btn btn-primary" id="openRegisterBtn2">Join Community</button>
      `;
      $('openLoginBtn2').addEventListener('click', () => { switchAuthTab('login'); openModal('authModal'); });
      $('openRegisterBtn2').addEventListener('click', () => { switchAuthTab('register'); openModal('authModal'); });
    }
  }

  // Tabs
  document.querySelectorAll('#workspaceTabs .tab').forEach((tab) => {
    tab.addEventListener('click', () => {
      document.querySelectorAll('#workspaceTabs .tab').forEach((t) => t.classList.remove('active'));
      document.querySelectorAll('.tab-panel').forEach((p) => p.classList.add('hidden'));
      tab.classList.add('active');
      $('tab-' + tab.dataset.tab).classList.remove('hidden');
      if (tab.dataset.tab === 'coordinator') loadCoordinator();
      if (tab.dataset.tab === 'reports') loadReports();
      if (tab.dataset.tab === 'directory') loadDirectory();
    });
  });

  // Load workspace data
  async function loadAllWorkspaceData() {
    await Promise.all([loadWallet(), loadBrowseRequests(), loadMyExchanges(), loadProfilePanel()]);
  }

  async function loadWallet() {
    const data = await api('/api/wallet');
    const avail = Number(data.wallet.availableCredits).toFixed(2);
    const held = Number(data.wallet.heldCredits).toFixed(2);
    $('hdrAvailCredits').textContent = `${avail} cr`;
    $('hdrHeldCredits').textContent = `${held} cr`;
    $('walletAvail').textContent = `${avail} hrs`;
    $('walletHeld').textContent = `${held} hrs`;

    $('walletTxBody').innerHTML = data.transactions.map((tx) => `
      <tr>
        <td>${new Date(tx.createdAt).toLocaleString()}</td>
        <td><span class="badge badge-sage">${esc(tx.txType)}</span></td>
        <td><strong>${Number(tx.amount) >= 0 ? '+' : ''}${Number(tx.amount).toFixed(2)}</strong></td>
        <td>${Number(tx.balanceAfter).toFixed(2)}</td>
        <td>${esc(tx.description)}</td>
      </tr>
    `).join('') || '<tr><td colspan="5">No transactions yet.</td></tr>';
  }

  async function loadBrowseRequests() {
    const params = new URLSearchParams();
    if ($('filterCategory').value) params.set('category', $('filterCategory').value);
    if ($('filterArea').value) params.set('area', $('filterArea').value);
    if ($('filterDate').value) params.set('date', $('filterDate').value);
    if ($('filterKeyword').value) params.set('keyword', $('filterKeyword').value);
    params.set('status', 'OPEN');

    const list = await api('/api/requests?' + params.toString());
    $('requestsList').innerHTML = list.map((r) => {
      const isMine = r.requesterId === state.user.id;
      return `
        <article class="card req-card">
          <div>
            <div class="req-meta">
              <span class="badge badge-saffron">${esc(r.category)}</span>
              <span class="badge badge-sage">${r.matchScore}% match</span>
              <span>${esc(r.area)}</span>
            </div>
            <h4 style="margin:10px 0 6px;">${esc(r.title)}</h4>
            <p class="muted">${esc(r.description)}</p>
            <div class="req-meta">
              <span>By <strong>${esc(r.requesterName)}</strong></span> &bull;
              <span>${esc(r.scheduledDate)}</span> &bull;
              <span><strong>${Number(r.durationHours).toFixed(1)} hrs</strong></span>
            </div>
            <small class="muted">${esc(r.matchReason)}</small>
          </div>
          <div class="req-actions">
            ${isMine ? '<span class="muted">Your posted request</span>' :
              `<button class="btn btn-primary btn-sm" onclick="window.tbAccept(${r.id})">Accept &amp; Help</button>`}
          </div>
        </article>
      `;
    }).join('') || '<p class="muted">No open requests match your filters right now.</p>';
  }

  $('filterForm').addEventListener('submit', (e) => { e.preventDefault(); loadBrowseRequests(); });
  $('clearFiltersBtn').addEventListener('click', () => {
    $('filterForm').reset();
    loadBrowseRequests();
  });

  // Dynamic duration cap on New Request modal
  $('reqCategory').addEventListener('change', () => {
    const isDigital = $('reqCategory').value === 'DIGITAL_HELP';
    $('reqDuration').max = isDigital ? '2.0' : '4.0';
    if (isDigital && Number($('reqDuration').value) > 2.0) $('reqDuration').value = '2.0';
  });

  $('openNewRequestBtn').addEventListener('click', () => openModal('requestModal'));
  $('newRequestForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await api('/api/requests', {
        method: 'POST',
        body: JSON.stringify({
          title: $('reqTitle').value,
          category: $('reqCategory').value,
          area: $('reqArea').value,
          scheduledDate: $('reqDate').value,
          durationHours: Number($('reqDuration').value),
          description: $('reqDesc').value
        })
      });
      closeModal('requestModal');
      $('newRequestForm').reset();
      await loadAllWorkspaceData();
      showToast('Help request posted and credits placed in escrow.');
    } catch (err) {
      showToast(err.message, true);
    }
  });

  async function loadMyExchanges() {
    const list = await api('/api/requests/mine');
    $('myExchangesList').innerHTML = list.map((r) => {
      const isReq = r.requesterId === state.user.id;
      const isVol = r.volunteerId === state.user.id;
      const canConfirm = r.status === 'ACCEPTED' && ((isReq && !r.requesterConfirmed) || (isVol && !r.volunteerConfirmed));
      const canCancel = isReq && (r.status === 'OPEN' || r.status === 'ACCEPTED');
      const canDispute = r.status === 'ACCEPTED';
      const canRate = r.status === 'COMPLETED';
      return `
        <article class="card req-card">
          <div>
            <div class="req-meta">
              <span class="badge ${r.status === 'COMPLETED' ? 'badge-sage' : r.status === 'DISPUTED' ? 'badge-coral' : 'badge-saffron'}">${esc(r.status)}</span>
              <span>${esc(r.category)}</span> &bull; <span>${Number(r.durationHours).toFixed(1)} hrs</span>
            </div>
            <h4 style="margin:8px 0 4px;">${esc(r.title)}</h4>
            <p class="muted" style="margin:0 0 8px;">Requester: <strong>${esc(r.requesterName)}</strong> | Volunteer: <strong>${esc(r.volunteerName || 'Waiting')}</strong></p>
            ${r.status === 'ACCEPTED' ? `<small class="muted">Confirmations: Requester (${r.requesterConfirmed ? 'Yes' : 'Pending'}) &bull; Volunteer (${r.volunteerConfirmed ? 'Yes' : 'Pending'})</small>` : ''}
            ${r.disputeReason ? `<small class="badge badge-coral">${esc(r.disputeReason)}</small>` : ''}
          </div>
          <div class="req-actions">
            ${canConfirm ? `<button class="btn btn-primary btn-sm" onclick="window.tbConfirm(${r.id})">Confirm Completion</button>` : ''}
            ${canCancel ? `<button class="btn btn-outline btn-sm" onclick="window.tbCancel(${r.id})">Cancel</button>` : ''}
            ${canDispute ? `<button class="btn btn-coral btn-sm" onclick="window.tbDispute(${r.id})">Raise Dispute</button>` : ''}
            ${canRate ? `<button class="btn btn-outline btn-sm" onclick="window.tbOpenRate(${r.id})">Rate Partner</button>` : ''}
          </div>
        </article>
      `;
    }).join('') || '<p class="muted">You have no exchanges yet.</p>';
  }

  window.tbAccept = async (id) => {
    try {
      await api(`/api/requests/${id}/accept`, { method: 'POST' });
      await loadAllWorkspaceData();
      showToast('Request accepted! Thank you for making time.');
    } catch (err) { showToast(err.message, true); }
  };

  window.tbConfirm = async (id) => {
    try {
      const updated = await api(`/api/requests/${id}/confirm`, { method: 'POST' });
      await loadAllWorkspaceData();
      showToast(updated.status === 'COMPLETED' ? 'Both parties confirmed! Time credits transferred.' : 'Completion confirmed. Waiting for partner.');
    } catch (err) { showToast(err.message, true); }
  };

  window.tbCancel = async (id) => {
    try {
      await api(`/api/requests/${id}/cancel`, { method: 'POST' });
      await loadAllWorkspaceData();
      showToast('Request cancelled and held credits released.');
    } catch (err) { showToast(err.message, true); }
  };

  window.tbDispute = async (id) => {
    const reason = prompt('Please enter a brief reason for raising a dispute:');
    if (!reason) return;
    try {
      await api(`/api/requests/${id}/dispute`, { method: 'POST', body: JSON.stringify({ reason }) });
      await loadAllWorkspaceData();
      showToast('Dispute flagged for Coordinator review.');
    } catch (err) { showToast(err.message, true); }
  };

  window.tbOpenRate = (id) => {
    $('rateRequestId').value = id;
    openModal('ratingModal');
  };

  $('ratingForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await api('/api/ratings', {
        method: 'POST',
        body: JSON.stringify({
          requestId: Number($('rateRequestId').value),
          score: Number($('rateScore').value),
          comment: $('rateComment').value
        })
      });
      closeModal('ratingModal');
      $('ratingForm').reset();
      showToast('Rating submitted!');
    } catch (err) { showToast(err.message, true); }
  });

  // Profile & Skills
  async function loadProfilePanel() {
    const me = await api(`/api/profiles/${state.user.id}`);
    state.user = me;
    $('profName').value = me.fullName || '';
    $('profArea').value = me.area || '';
    $('profPhone').value = me.phone || '';
    $('profBio').value = me.bio || '';
    renderSkills(me.skills || []);

    const ratings = await api(`/api/ratings/member/${state.user.id}`);
    $('myRatingsList').innerHTML = ratings.map((rt) => `
      <div style="padding:8px 0;border-bottom:1px solid var(--border);">
        <strong>${'&#9733;'.repeat(rt.score)}</strong> by ${esc(rt.raterName)}
        <div class="muted">${esc(rt.comment)}</div>
      </div>
    `).join('') || '<p class="muted">No ratings yet.</p>';
  }

  function renderSkills(skills) {
    $('mySkillsList').innerHTML = skills.map((s) => `
      <span class="chip">${esc(s.name)} (${esc(s.proficiency)})
        <button type="button" onclick="window.tbRemoveSkill(${s.id})">&times;</button>
      </span>
    `).join('') || '<span class="muted">No skills added yet.</span>';
  }

  $('profileForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const updated = await api('/api/profiles/me', {
        method: 'PUT',
        body: JSON.stringify({
          fullName: $('profName').value,
          area: $('profArea').value,
          phone: $('profPhone').value,
          bio: $('profBio').value
        })
      });
      state.user = updated;
      renderAuthState();
      showToast('Profile saved.');
    } catch (err) { showToast(err.message, true); }
  });

  $('addSkillForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const skills = await api('/api/profiles/me/skills', {
        method: 'POST',
        body: JSON.stringify({
          name: $('newSkillName').value,
          category: $('newSkillCat').value,
          proficiency: $('newSkillProf').value
        })
      });
      $('newSkillName').value = '';
      renderSkills(skills);
      showToast('Skill added.');
    } catch (err) { showToast(err.message, true); }
  });

  window.tbRemoveSkill = async (skillId) => {
    const skills = await api(`/api/profiles/me/skills/${skillId}`, { method: 'DELETE' });
    renderSkills(skills);
  };

  // Directory
  async function loadDirectory() {
    const members = await api('/api/profiles');
    $('directoryGrid').innerHTML = members.map((m) => `
      <article class="card">
        <div class="req-meta">
          <span class="badge badge-saffron">${esc(m.roleBadge)}</span>
          <span class="badge ${m.verified ? 'badge-sage' : 'badge-coral'}">${m.verified ? 'Verified' : 'Unverified'}</span>
        </div>
        <h4 style="margin:8px 0 4px;">${esc(m.fullName)}</h4>
        <div class="muted">${esc(m.area)} &bull; Avg Rating: ${m.averageRating || 'N/A'}</div>
        <p class="muted" style="font-size:0.86rem;">${esc(m.bio)}</p>
        <div class="chips-wrap">${(m.skills || []).map((s) => `<span class="chip">${esc(s.name)}</span>`).join('')}</div>
      </article>
    `).join('');
  }

  // Coordinator
  async function loadCoordinator() {
    const data = await api('/api/coordinator/overview');
    const st = data.stats;
    $('coordStatsGrid').innerHTML = `
      <div class="card stat-card"><small>Members</small><strong>${st.totalMembers}</strong></div>
      <div class="card stat-card"><small>Verified</small><strong>${st.verifiedMembers}</strong></div>
      <div class="card stat-card"><small>Completed</small><strong>${st.completedRequests}</strong></div>
      <div class="card stat-card"><small>Hours Exchanged</small><strong>${Number(st.totalHoursExchanged).toFixed(1)}</strong></div>
      <div class="card stat-card"><small>Pool &amp; Circulation</small><strong>${Number(st.totalCreditsInCirculation).toFixed(1)} cr</strong></div>
    `;

    $('coordMembersBody').innerHTML = data.members.map((m) => `
      <tr>
        <td>${esc(m.fullName)}</td>
        <td>${esc(m.role)}</td>
        <td>${esc(m.area)}</td>
        <td>${m.verified ? 'Yes' : 'No'}</td>
        <td class="req-actions">
          <button class="btn btn-outline btn-sm" onclick="window.tbVerify(${m.id}, ${!m.verified})">${m.verified ? 'Revoke' : 'Verify'}</button>
          <button class="btn btn-primary btn-sm" onclick="window.tbGrantPool(${m.id})">+2 Pool</button>
        </td>
      </tr>
    `).join('');

    $('coordDisputesList').innerHTML = data.disputes.map((d) => `
      <div style="padding:10px 0;border-bottom:1px solid var(--border);">
        <strong>#${d.id} ${esc(d.title)}</strong>
        <div class="muted">${esc(d.disputeReason)}</div>
        <div class="req-actions" style="margin-top:8px;">
          <button class="btn btn-outline btn-sm" onclick="window.tbResolve(${d.id}, 'REFUND_REQUESTER')">Refund Requester</button>
          <button class="btn btn-primary btn-sm" onclick="window.tbResolve(${d.id}, 'PAY_VOLUNTEER')">Pay Volunteer</button>
        </div>
      </div>
    `).join('') || '<p class="muted">No open disputes.</p>';
  }

  window.tbVerify = async (id, verified) => {
    await api(`/api/coordinator/verify/${id}`, { method: 'POST', body: JSON.stringify({ verified }) });
    loadCoordinator();
    showToast('Member verification updated.');
  };

  window.tbGrantPool = async (id) => {
    await api('/api/coordinator/pool/grant', {
      method: 'POST',
      body: JSON.stringify({ userId: id, amount: 2.0, reason: 'Coordinator Community Pool support grant' })
    });
    loadCoordinator();
    loadWallet();
    showToast('Granted 2.00 credits from Community Pool.');
  };

  window.tbResolve = async (id, outcome) => {
    await api(`/api/coordinator/disputes/${id}/resolve`, {
      method: 'POST',
      body: JSON.stringify({ outcome, note: 'Reviewed by coordinator' })
    });
    loadCoordinator();
    showToast('Dispute resolved.');
  };

  // Reports
  async function loadReports() {
    const rep = await api('/api/reports/summary');
    $('repCatBody').innerHTML = rep.hoursByCategory.map((r) => `
      <tr><td>${esc(r.category)}</td><td>${r.completed_count}</td><td>${Number(r.total_hours).toFixed(1)}</td></tr>
    `).join('') || '<tr><td colspan="3">No completed sessions yet.</td></tr>';

    $('repAreaBody').innerHTML = rep.hoursByArea.map((r) => `
      <tr><td>${esc(r.area)}</td><td>${r.completed_count}</td><td>${Number(r.total_hours).toFixed(1)}</td></tr>
    `).join('') || '<tr><td colspan="3">No completed sessions yet.</td></tr>';

    $('repVolBody').innerHTML = rep.volunteerContributions.map((r) => `
      <tr>
        <td>${esc(r.full_name)}</td>
        <td>${esc(r.role)}</td>
        <td>${esc(r.area)}</td>
        <td>${r.completed_sessions}</td>
        <td>${Number(r.total_hours).toFixed(1)}</td>
        <td>${Number(r.avg_rating).toFixed(1)}</td>
        <td><a href="/api/reports/certificate/${r.id}" target="_blank" class="btn btn-outline btn-sm">Certificate</a></td>
      </tr>
    `).join('');
  }

  // Scroll-triggered reveal animations for landing page sections
  function initScrollReveal() {
    const reveals = document.querySelectorAll('.reveal');
    if (!('IntersectionObserver' in window)) {
      reveals.forEach((el) => el.classList.add('in-view'));
      return;
    }
    const observer = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('in-view');
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12 });
    reveals.forEach((el) => observer.observe(el));
  }

  // Senior-friendly Text Size Switcher (A / A+ / A++)
  function applyFontScale(mode) {
    document.documentElement.classList.remove('font-lg', 'font-xl');
    if (mode === 'lg') document.documentElement.classList.add('font-lg');
    if (mode === 'xl') document.documentElement.classList.add('font-xl');
    document.querySelectorAll('.a11y-btn').forEach((b) => b.classList.toggle('active', b.dataset.font === mode));
    try { localStorage.setItem('tb_font_size', mode); } catch { /* ignore */ }
  }
  document.querySelectorAll('.a11y-btn').forEach((btn) => {
    btn.addEventListener('click', () => applyFontScale(btn.dataset.font));
  });

  // Bootstrap session on page load
  (async function init() {
    try { applyFontScale(localStorage.getItem('tb_font_size') || 'normal'); } catch { /* ignore */ }
    initScrollReveal();
    try {
      const pub = await api('/api/public/summary');
      if (pub && pub.members !== undefined) $('statMembers').textContent = pub.members;
    } catch { /* ignore if server initializing */ }
    try {
      const me = await api('/api/auth/me');
      if (me && me.authenticated) {
        setAuthenticatedUser(me);
      } else {
        renderAuthState();
      }
    } catch {
      renderAuthState();
    }
  })();
})();
