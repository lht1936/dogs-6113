const app = getApp();

Page({
  data: {
    userInfo: null,
    isRecording: false,
    isProcessing: false,
    recordingTime: 0,
    recordingTimer: null,
    resultText: '',
    resultStatus: '',
    hasResult: false,
    showLoading: false,
    loadingText: '正在处理中...'
  },

  onLoad() {
    this.initUser();
  },

  onShow() {
    this.refreshUserInfo();
  },

  onUnload() {
    this.stopRecordingTimer();
  },

  initUser() {
    app.ensureLogin().then(userInfo => {
      this.setData({ userInfo });
    }).catch(err => {
      console.error('登录失败', err);
      wx.showToast({
        title: '登录失败',
        icon: 'none'
      });
    });
  },

  refreshUserInfo() {
    const openId = app.globalData.openId;
    if (!openId) return;

    wx.request({
      url: app.globalData.baseUrl + '/user/info?openId=' + openId,
      method: 'GET',
      success: (res) => {
        if (res.data.success) {
          this.setData({ userInfo: res.data.data });
        }
      }
    });
  },

  startRecording() {
    if (this.data.isRecording) return;

    const remainingCount = this.data.userInfo?.remainingCount || 0;
    if (remainingCount <= 0) {
      wx.showModal({
        title: '提示',
        content: '今日识别次数已用完，分享小程序可获得更多次数',
        confirmText: '去分享',
        cancelText: '取消',
        success: (res) => {
          if (res.confirm) {
            wx.showToast({
              title: '点击右上角分享',
              icon: 'none'
            });
          }
        }
      });
      return;
    }

    this.setData({
      isRecording: true,
      recordingTime: 0
    });

    this.startRecordingTimer();

    wx.startRecord({
      success: (res) => {
        this.stopRecordingTimer();
        this.setData({ isRecording: false });
        this.uploadAndRecognize(res.tempFilePath);
      },
      fail: (err) => {
        this.stopRecordingTimer();
        this.setData({ isRecording: false });
        console.error('录音失败', err);
        
        if (err.errMsg && err.errMsg.includes('auth')) {
          wx.showModal({
            title: '权限提示',
            content: '需要开启麦克风权限才能使用语音识别功能',
            confirmText: '去设置',
            success: (res) => {
              if (res.confirm) {
                wx.openSetting();
              }
            }
          });
        } else {
          wx.showToast({
            title: '录音失败',
            icon: 'none'
          });
        }
      }
    });
  },

  stopRecording() {
    if (!this.data.isRecording) return;

    this.stopRecordingTimer();
    this.setData({ isRecording: false });

    wx.stopRecord();
  },

  startRecordingTimer() {
    const timer = setInterval(() => {
      const newTime = this.data.recordingTime + 1;
      this.setData({ recordingTime: newTime });
      
      if (newTime >= 60) {
        this.stopRecording();
      }
    }, 1000);

    this.setData({ recordingTimer: timer });
  },

  stopRecordingTimer() {
    if (this.data.recordingTimer) {
      clearInterval(this.data.recordingTimer);
      this.setData({ recordingTimer: null });
    }
  },

  uploadAndRecognize(tempFilePath) {
    const openId = app.globalData.openId;
    if (!openId) {
      wx.showToast({
        title: '请先登录',
        icon: 'none'
      });
      return;
    }

    this.setData({
      showLoading: true,
      loadingText: '正在识别中...'
    });

    wx.uploadFile({
      url: app.globalData.baseUrl + '/recognize',
      filePath: tempFilePath,
      name: 'audio',
      formData: {
        openId: openId
      },
      success: (res) => {
        try {
          const data = JSON.parse(res.data);
          if (data.success) {
            this.setData({
              resultText: data.data.resultText,
              resultStatus: data.data.status,
              hasResult: true,
              userInfo: data.userInfo
            });

            wx.showToast({
              title: '识别成功',
              icon: 'success'
            });
          } else {
            this.setData({
              resultText: '',
              resultStatus: 'failed',
              hasResult: true
            });

            wx.showToast({
              title: data.message || '识别失败',
              icon: 'none'
            });
          }
        } catch (e) {
          console.error('解析响应失败', e);
          wx.showToast({
            title: '识别失败',
            icon: 'none'
          });
        }
      },
      fail: (err) => {
        console.error('上传失败', err);
        wx.showToast({
          title: '网络错误',
          icon: 'none'
        });
      },
      complete: () => {
        this.setData({ showLoading: false });
      }
    });
  },

  copyResult() {
    if (!this.data.resultText) return;

    wx.setClipboardData({
      data: this.data.resultText,
      success: () => {
        wx.showToast({
          title: '已复制到剪贴板',
          icon: 'success'
        });
      }
    });
  },

  clearResult() {
    this.setData({
      resultText: '',
      resultStatus: '',
      hasResult: false
    });
  },

  onShareAppMessage() {
    const openId = app.globalData.openId;
    
    return {
      title: '语音识别助手，帮你把语音转文字',
      path: '/pages/index/index?shareFrom=' + (openId || ''),
      imageUrl: '/assets/images/share.png'
    };
  },

  onShareTimeline() {
    return {
      title: '语音识别助手，帮你把语音转文字',
      imageUrl: '/assets/images/share.png'
    };
  }
});
