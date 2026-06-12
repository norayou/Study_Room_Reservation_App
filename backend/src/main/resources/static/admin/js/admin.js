(function () {
  var DISMISS_MS = 10000;
  var activeModal = null;
  var ORDERS_REFRESH_MS = 5000;

  var ORDER_STATUS = {
    pending: { label: '待签到', cls: 'badge-amber' },
    ongoing: { label: '进行中', cls: 'badge-blue' },
    completed: { label: '已完成', cls: 'badge-green' },
    cancelled: { label: '已取消', cls: 'badge-gray' }
  };

  function dismissAlert(el) {
    if (!el || el.classList.contains('alert-dismiss')) {
      return;
    }
    el.classList.add('alert-dismiss');
    window.setTimeout(function () {
      if (el.parentNode) {
        el.parentNode.removeChild(el);
      }
    }, 400);
  }

  document.querySelectorAll('.alert-success, .alert-error').forEach(function (el) {
    window.setTimeout(function () {
      dismissAlert(el);
    }, DISMISS_MS);
  });

  function closeModal(modal) {
    if (!modal) {
      return;
    }
    modal.classList.remove('is-open');
    modal.setAttribute('aria-hidden', 'true');
    document.body.classList.remove('modal-open');
    if (activeModal === modal) {
      activeModal = null;
    }
  }

  function openModal(modalId) {
    var modal = document.getElementById(modalId);
    if (!modal) {
      return;
    }
    if (activeModal && activeModal !== modal) {
      closeModal(activeModal);
    }
    modal.classList.add('is-open');
    modal.setAttribute('aria-hidden', 'false');
    document.body.classList.add('modal-open');
    activeModal = modal;
    var first = modal.querySelector(
      'input:not([type="hidden"]):not([disabled]), select:not([disabled]), textarea:not([disabled])'
    );
    if (first) {
      window.setTimeout(function () {
        first.focus();
      }, 80);
    }
  }

  function toDatasetKey(fieldName) {
    return fieldName.replace(/-([a-z])/g, function (_, c) {
      return c.toUpperCase();
    });
  }

  function fillOrderDetail(payload) {
    var map = {
      'detail-check-in-deadline': 'checkInDeadline',
      'detail-check-in-time': 'checkInTime',
      'detail-duration': 'duration',
      'detail-extend-note': 'extendNote',
      'detail-created-at': 'createdAt'
    };
    Object.keys(map).forEach(function (id) {
      var el = document.getElementById(id);
      if (!el) {
        return;
      }
      var val = payload.dataset[map[id]];
      el.textContent = val !== undefined && val !== '' ? val : '—';
    });
  }

  function fillFormFromPayload(form, payload) {
    if (!form || !payload) {
      return;
    }
    var data = payload.dataset;
    if (data.action) {
      form.action = data.action;
    }
    form.querySelectorAll('input, select, textarea').forEach(function (el) {
      if (!el.name) {
        return;
      }
      var key = toDatasetKey(el.name);
      if (data[key] === undefined) {
        return;
      }
      var val = data[key];
      if (el.type === 'checkbox') {
        el.checked = val === 'true';
      } else if (el.type === 'radio') {
        el.checked = el.value === val;
      } else {
        el.value = val;
      }
    });
  }

  function resetCreateForm(modal) {
    var form = modal.querySelector('form[data-modal-create]');
    if (!form) {
      return;
    }
    form.reset();
    form.querySelectorAll('input[type="checkbox"]').forEach(function (cb) {
      var def = cb.getAttribute('data-default-checked');
      cb.checked = def === 'true';
    });
  }

  function escapeHtml(value) {
    return String(value == null ? '' : value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function orderStatusMeta(status) {
    return ORDER_STATUS[status] || { label: status || '—', cls: 'badge-gray' };
  }

  function isOrderCancellable(status) {
    return status === 'pending' || status === 'ongoing';
  }

  function initOrdersPage() {
    var form = document.getElementById('orders-batch-form');
    if (!form) {
      return;
    }

    var selectAll = document.getElementById('select-all-orders');
    var countEl = document.getElementById('orders-selected-count');
    var cancellableTotalEl = document.getElementById('orders-cancellable-total');
    var batchBar = document.getElementById('orders-batch-bar');
    var tbody = document.getElementById('orders-tbody');
    var table = document.getElementById('orders-table');
    var emptyState = document.getElementById('orders-empty-state');
    var statusEl = document.getElementById('orders-refresh-status');
    var autoRefreshToggle = document.getElementById('orders-auto-refresh');
    var refreshNowBtn = document.getElementById('orders-refresh-now');
    var refreshTimer = null;
    var isFetching = false;

    var filterStatus = form.getAttribute('data-filter-status') || '';
    var filterRoomId = form.getAttribute('data-filter-room-id') || '';

    function orderCheckboxes() {
      return form.querySelectorAll('input.order-select-cb');
    }

    function selectedOrderIds() {
      var ids = [];
      form.querySelectorAll('input.order-select-cb:checked').forEach(function (cb) {
        ids.push(cb.value);
      });
      return ids;
    }

    function updateBatchUi() {
      var boxes = orderCheckboxes();
      var checked = form.querySelectorAll('input.order-select-cb:checked');
      if (countEl) {
        countEl.textContent = String(checked.length);
      }
      if (selectAll) {
        selectAll.indeterminate = checked.length > 0 && checked.length < boxes.length;
        selectAll.checked = boxes.length > 0 && checked.length === boxes.length;
      }
    }

    function buildOrderRow(order, selectedIds) {
      var cancellable = isOrderCancellable(order.status);
      var meta = orderStatusMeta(order.status);
      var checkCell = '';
      if (cancellable) {
        var checked = selectedIds.indexOf(String(order.id)) >= 0 ? ' checked' : '';
        checkCell =
          '<td class="col-check"><input type="checkbox" class="order-select-cb" name="orderIds" value="' +
          escapeHtml(order.id) +
          '"' +
          checked +
          '/></td>';
      } else {
        checkCell = '<td class="col-check"></td>';
      }

      var cancelForm = '';
      if (cancellable) {
        var roomHidden =
          filterRoomId !== ''
            ? '<input type="hidden" name="roomId" value="' + escapeHtml(filterRoomId) + '"/>'
            : '';
        cancelForm =
          '<form action="/admin/orders/' +
          encodeURIComponent(order.id) +
          '/cancel" method="post" style="display:inline">' +
          '<input type="hidden" name="status" value="' +
          escapeHtml(filterStatus) +
          '"/>' +
          roomHidden +
          '<button type="submit" class="btn-action btn-action-danger" onclick="return confirm(\'确定取消该预约？\');">' +
          '<span class="btn-action-icon" aria-hidden="true">✕</span>取消</button></form>';
      }

      return (
        '<tr>' +
        checkCell +
        '<td>' +
        escapeHtml(order.id) +
        '</td>' +
        '<td>' +
        escapeHtml(order.userAccount) +
        '</td>' +
        '<td>' +
        escapeHtml(order.roomName) +
        '</td>' +
        '<td><span>' +
        escapeHtml(order.seatNumber) +
        '</span> 号</td>' +
        '<td><span>' +
        escapeHtml(order.date) +
        '</span> · <span>' +
        escapeHtml(order.timeSlot) +
        '</span></td>' +
        '<td><span class="badge ' +
        meta.cls +
        '">' +
        escapeHtml(meta.label) +
        '</span></td>' +
        '<td class="text-right actions-cell">' +
        '<span class="edit-payload" data-check-in-deadline="' +
        escapeHtml(order.checkInDeadline || '—') +
        '" data-check-in-time="' +
        escapeHtml(order.checkInTime || '—') +
        '" data-duration="' +
        escapeHtml(order.duration || '—') +
        '" data-extend-note="' +
        escapeHtml(order.extendNote || '—') +
        '" data-created-at="' +
        escapeHtml(order.createdAt || '—') +
        '"></span>' +
        '<button type="button" class="btn-action btn-action-info btn-modal-edit" data-open-modal="modal-order-detail">' +
        '<span class="btn-action-icon" aria-hidden="true">ⓘ</span>详情</button>' +
        cancelForm +
        '</td></tr>'
      );
    }

    function renderOrders(items) {
      if (!tbody) {
        return;
      }

      var selectedIds = selectedOrderIds();
      var cancellableCount = 0;
      items.forEach(function (order) {
        if (isOrderCancellable(order.status)) {
          cancellableCount += 1;
        }
      });

      if (cancellableTotalEl) {
        cancellableTotalEl.textContent = String(cancellableCount);
      }
      if (batchBar) {
        batchBar.style.display = cancellableCount > 0 ? '' : 'none';
      }

      if (!items.length) {
        if (table) {
          table.style.display = 'none';
        }
        if (emptyState) {
          emptyState.style.display = '';
        }
        tbody.innerHTML = '';
        updateBatchUi();
        return;
      }

      if (table) {
        table.style.display = '';
      }
      if (emptyState) {
        emptyState.style.display = 'none';
      }

      tbody.innerHTML = items.map(function (order) {
        return buildOrderRow(order, selectedIds);
      }).join('');

      updateBatchUi();
    }

    function setRefreshStatus(text, updating) {
      if (!statusEl) {
        return;
      }
      statusEl.textContent = text;
      statusEl.classList.toggle('is-updating', !!updating);
    }

    function buildOrdersDataUrl() {
      var params = new URLSearchParams();
      if (filterStatus) {
        params.set('status', filterStatus);
      }
      if (filterRoomId) {
        params.set('roomId', filterRoomId);
      }
      var qs = params.toString();
      return '/admin/orders/data' + (qs ? '?' + qs : '');
    }

    function refreshOrders(manual) {
      if (isFetching || document.body.classList.contains('modal-open')) {
        return;
      }
      isFetching = true;
      setRefreshStatus(manual ? '正在刷新…' : '自动同步中…', true);

      fetch(buildOrdersDataUrl(), {
        credentials: 'same-origin',
        headers: { Accept: 'application/json' }
      })
        .then(function (res) {
          if (!res.ok) {
            throw new Error('refresh failed');
          }
          return res.json();
        })
        .then(function (data) {
          renderOrders(data.items || []);
          var updatedAt = data.updatedAt || '';
          if (autoRefreshToggle && autoRefreshToggle.checked) {
            setRefreshStatus('自动刷新已开启 · 最后更新 ' + updatedAt, false);
          } else {
            setRefreshStatus('自动刷新已关闭 · 最后更新 ' + updatedAt, false);
          }
        })
        .catch(function () {
          setRefreshStatus('刷新失败，请稍后重试或手动刷新页面', false);
        })
        .finally(function () {
          isFetching = false;
        });
    }

    function scheduleAutoRefresh() {
      if (refreshTimer) {
        window.clearInterval(refreshTimer);
        refreshTimer = null;
      }
      if (autoRefreshToggle && autoRefreshToggle.checked) {
        refreshTimer = window.setInterval(function () {
          if (document.visibilityState === 'visible') {
            refreshOrders(false);
          }
        }, ORDERS_REFRESH_MS);
      }
    }

    if (selectAll) {
      selectAll.addEventListener('change', function () {
        orderCheckboxes().forEach(function (cb) {
          cb.checked = selectAll.checked;
        });
        updateBatchUi();
      });
    }

    form.addEventListener('change', function (e) {
      if (e.target.classList.contains('order-select-cb')) {
        updateBatchUi();
      }
    });

    form.addEventListener('submit', function (e) {
      var checked = form.querySelectorAll('input.order-select-cb:checked');
      if (checked.length === 0) {
        e.preventDefault();
        window.alert('请先勾选要取消的订单（仅待签到/进行中可取消）');
        return;
      }
      if (!window.confirm('确定批量取消选中的 ' + checked.length + ' 个预约？')) {
        e.preventDefault();
      }
    });

    if (refreshNowBtn) {
      refreshNowBtn.addEventListener('click', function () {
        refreshOrders(true);
      });
    }

    if (autoRefreshToggle) {
      autoRefreshToggle.addEventListener('change', function () {
        scheduleAutoRefresh();
        if (autoRefreshToggle.checked) {
          refreshOrders(false);
        } else {
          setRefreshStatus('自动刷新已关闭', false);
        }
      });
    }

    document.addEventListener('visibilitychange', function () {
      if (document.visibilityState === 'visible' && autoRefreshToggle && autoRefreshToggle.checked) {
        refreshOrders(false);
      }
    });

    updateBatchUi();
    scheduleAutoRefresh();
    window.setTimeout(function () {
      refreshOrders(false);
    }, 1200);
  }

  document.addEventListener('click', function (e) {
    var openBtn = e.target.closest('[data-open-modal]');
    if (openBtn) {
      e.preventDefault();
      var modalId = openBtn.getAttribute('data-open-modal');
      var modal = document.getElementById(modalId);
      if (!modal) {
        return;
      }
      if (openBtn.classList.contains('btn-modal-edit')) {
        var row = openBtn.closest('tr') || openBtn.closest('.room-card');
        var payload = row ? row.querySelector('.edit-payload') : null;
        if (modalId === 'modal-order-detail' && payload) {
          fillOrderDetail(payload);
        } else {
          fillFormFromPayload(modal.querySelector('form'), payload);
        }
      } else if (modal.querySelector('form[data-modal-create]')) {
        resetCreateForm(modal);
      }
      if (openBtn.hasAttribute('data-modal-title')) {
        var titleEl = modal.querySelector('.admin-modal-header h3');
        if (titleEl) {
          titleEl.textContent = openBtn.getAttribute('data-modal-title');
        }
      }
      openModal(modalId);
      return;
    }

    if (e.target.closest('[data-close-modal]')) {
      e.preventDefault();
      closeModal(e.target.closest('.admin-modal'));
      return;
    }

    if (e.target.classList.contains('admin-modal-backdrop')) {
      closeModal(e.target.closest('.admin-modal'));
    }
  });

  document.addEventListener('keydown', function (e) {
    if (e.key !== 'Escape') {
      return;
    }
    if (activeModal) {
      closeModal(activeModal);
      return;
    }
    var shell = document.querySelector('.admin-shell.sidebar-open');
    if (shell) {
      shell.classList.remove('sidebar-open');
    }
  });

  function initAdminSidebar() {
    var shell = document.querySelector('.admin-shell');
    if (!shell) {
      return;
    }
    var sidebar = shell.querySelector('.admin-sidebar');
    if (!sidebar) {
      return;
    }

    var savedWidth = parseInt(localStorage.getItem('admin-sidebar-width') || '', 10);
    if (savedWidth >= 176 && savedWidth <= 320) {
      shell.style.setProperty('--admin-sidebar-width', savedWidth + 'px');
    }

    if (!shell.querySelector('.sidebar-backdrop')) {
      var backdrop = document.createElement('div');
      backdrop.className = 'sidebar-backdrop';
      backdrop.setAttribute('data-close-sidebar', 'true');
      shell.insertBefore(backdrop, shell.querySelector('.admin-main'));
    }

    if (!shell.querySelector('.sidebar-toggle')) {
      var toggle = document.createElement('button');
      toggle.type = 'button';
      toggle.className = 'sidebar-toggle';
      toggle.setAttribute('aria-label', '打开菜单');
      toggle.textContent = '\u2630';
      shell.appendChild(toggle);

      toggle.addEventListener('click', function () {
        var open = !shell.classList.contains('sidebar-open');
        shell.classList.toggle('sidebar-open', open);
        toggle.setAttribute('aria-label', open ? '关闭菜单' : '打开菜单');
      });
    }

    shell.querySelectorAll('[data-close-sidebar]').forEach(function (el) {
      el.addEventListener('click', function () {
        shell.classList.remove('sidebar-open');
        var toggleBtn = shell.querySelector('.sidebar-toggle');
        if (toggleBtn) {
          toggleBtn.setAttribute('aria-label', '打开菜单');
        }
      });
    });

    sidebar.querySelectorAll('.nav-link').forEach(function (link) {
      link.addEventListener('click', function () {
        if (window.matchMedia('(max-width: 768px)').matches) {
          shell.classList.remove('sidebar-open');
        }
      });
    });

    var handle = sidebar.querySelector('.sidebar-resize-handle');
    if (!handle) {
      return;
    }

    var minWidth = 176;
    var maxWidth = 320;
    var startX = 0;
    var startWidth = 0;

    function onResizeMove(e) {
      var width = Math.min(maxWidth, Math.max(minWidth, startWidth + (e.clientX - startX)));
      shell.style.setProperty('--admin-sidebar-width', width + 'px');
    }

    function onResizeEnd() {
      document.removeEventListener('mousemove', onResizeMove);
      document.removeEventListener('mouseup', onResizeEnd);
      document.body.classList.remove('sidebar-resizing');
      localStorage.setItem('admin-sidebar-width', String(sidebar.offsetWidth));
    }

    handle.addEventListener('mousedown', function (e) {
      if (window.matchMedia('(max-width: 768px)').matches) {
        return;
      }
      e.preventDefault();
      startX = e.clientX;
      startWidth = sidebar.offsetWidth;
      document.body.classList.add('sidebar-resizing');
      document.addEventListener('mousemove', onResizeMove);
      document.addEventListener('mouseup', onResizeEnd);
    });
  }

  function initSessionKeepalive() {
    if (!document.querySelector('.admin-shell')) {
      return;
    }
    var KEEPALIVE_MS = 2 * 60 * 1000;
    function ping() {
      fetch('/admin/session/ping', { credentials: 'same-origin' })
        .then(function (res) {
          return res.json();
        })
        .then(function (data) {
          if (data && data.ok === false) {
            window.location.href = '/admin/login';
          }
        })
        .catch(function () {});
    }
    ping();
    window.setInterval(ping, KEEPALIVE_MS);
    document.addEventListener('visibilitychange', function () {
      if (!document.hidden) {
        ping();
      }
    });
  }

  initAdminSidebar();
  initSessionKeepalive();
  initOrdersPage();
})();
