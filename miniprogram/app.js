App({
  globalData: {
    openId: null,
    userInfo: null,
    baseUrl: 'http://localhost:8080/api'
  },

  onLaunch() {
    this.checkLogin();
  },

  checkLogin() {
    const openId = wx.getStorageSync('openId');
    if (openId) {
      this.globalData.openId = openId;
      this.login(openId);
    }
  },

  login(openId) {
    return new Promise((resolve, reject) => {
      wx.request({
        url: this.globalData.baseUrl + '/login',
        method: 'POST',
        data: {
          openId: openId
        },
        success: (res) => {
          if (res.data.success) {
            this.globalData.openId = openId;
            this.globalData.userInfo = res.data.data;
            wx.setStorageSync('openId', openId);
            resolve(res.data.data);
          } else {
            reject(res.data.message);
          }
        },
        fail: (err) => {
          reject(err);
        }
      });
    });
  },

  generateGuestId() {
    return 'guest_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);
  },

  ensureLogin() {
    if (this.globalData.openId) {
      return Promise.resolve(this.globalData.userInfo);
    }
    
    const guestId = this.generateGuestId();
    return this.login(guestId);
  },

  getUserInfo() {
    return this.globalData.userInfo;
  }
});
