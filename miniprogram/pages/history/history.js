const app = getApp();

Page({
  data: {
    records: [],
    page: 0,
    size: 10,
    total: 0,
    hasMore: true,
    loading: false,
    refreshing: false
  },

  onLoad() {
    this.loadRecords();
  },

  onShow() {
    this.refreshRecords();
  },

  onPullDownRefresh() {
    this.setData({ refreshing: true });
    this.refreshRecords().then(() => {
      wx.stopPullDownRefresh();
      this.setData({ refreshing: false });
    });
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.loadMore();
    }
  },

  refreshRecords() {
    this.setData({
      page: 0,
      records: [],
      hasMore: true
    });
    return this.loadRecords();
  },

  loadRecords() {
    const openId = app.globalData.openId;
    if (!openId) {
      return Promise.resolve();
    }

    this.setData({ loading: true });

    return new Promise((resolve) => {
      wx.request({
        url: app.globalData.baseUrl + '/records',
        method: 'GET',
        data: {
          openId: openId,
          page: this.data.page,
          size: this.data.size
        },
        success: (res) => {
          if (res.data.success) {
            const data = res.data.data;
            const newRecords = data.records || [];
            
            this.setData({
              records: [...this.data.records, ...newRecords],
              total: data.total,
              hasMore: this.data.page < data.totalPages - 1,
              page: this.data.page + 1
            });
          }
        },
        fail: (err) => {
          console.error('加载历史记录失败', err);
          wx.showToast({
            title: '加载失败',
            icon: 'none'
          });
        },
        complete: () => {
          this.setData({ loading: false });
          resolve();
        }
      });
    });
  },

  loadMore() {
    if (this.data.loading || !this.data.hasMore) {
      return;
    }
    this.loadRecords();
  },

  copyRecord(e) {
    const index = e.currentTarget.dataset.index;
    const record = this.data.records[index];
    
    if (!record || !record.resultText) {
      return;
    }

    wx.setClipboardData({
      data: record.resultText,
      success: () => {
        wx.showToast({
          title: '已复制',
          icon: 'success'
        });
      }
    });
  },

  formatDate(dateStr) {
    if (!dateStr) return '';
    
    const date = new Date(dateStr);
    const now = new Date();
    const diff = now - date;
    
    if (diff < 60000) {
      return '刚刚';
    } else if (diff < 3600000) {
      return Math.floor(diff / 60000) + '分钟前';
    } else if (diff < 86400000) {
      return Math.floor(diff / 3600000) + '小时前';
    } else {
      const month = (date.getMonth() + 1).toString().padStart(2, '0');
      const day = date.getDate().toString().padStart(2, '0');
      const hour = date.getHours().toString().padStart(2, '0');
      const minute = date.getMinutes().toString().padStart(2, '0');
      return `${month}-${day} ${hour}:${minute}`;
    }
  },

  getStatusText(status) {
    switch (status) {
      case 'success':
        return '识别成功';
      case 'failed':
        return '识别失败';
      case 'processing':
        return '处理中';
      default:
        return status;
    }
  },

  getStatusClass(status) {
    switch (status) {
      case 'success':
        return 'text-success';
      case 'failed':
        return 'text-danger';
      case 'processing':
        return 'text-warning';
      default:
        return 'text-muted';
    }
  },

  onShareAppMessage() {
    const openId = app.globalData.openId;
    
    return {
      title: '语音识别助手，帮你把语音转文字',
      path: '/pages/index/index?shareFrom=' + (openId || ''),
      imageUrl: '/assets/images/share.png'
    };
  }
});
