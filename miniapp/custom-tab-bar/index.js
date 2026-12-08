Component({
  data: {
    selected: 0,
    cartCount: 0,
    list: [
      {
        key: 'home',
        text: '首页',
        path: '/pages/index/index',
        icon: '/assets/icons/tab-home.png',
        active: '/assets/icons/tab-home-active.png'
      },
      {
        key: 'category',
        text: '分类',
        path: '/pages/category/category',
        icon: '/assets/icons/tab-category.png',
        active: '/assets/icons/tab-category-active.png'
      },
      {
        key: 'cart',
        text: '购物车',
        path: '/pages/cart/cart',
        icon: '/assets/icons/tab-cart.png',
        active: '/assets/icons/tab-cart-active.png'
      },
      {
        key: 'user',
        text: '我的',
        path: '/pages/user/user',
        icon: '/assets/icons/tab-user.png',
        active: '/assets/icons/tab-user-active.png'
      }
    ]
  },
  methods: {
    switchTab(e) {
      const { path, index } = e.currentTarget.dataset;
      if (index === this.data.selected) {
        return;
      }
      wx.switchTab({ url: path });
    }
  }
});