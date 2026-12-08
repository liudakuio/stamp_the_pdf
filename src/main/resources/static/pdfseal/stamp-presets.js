(function (global) {
  'use strict';

  // 固定盖章预设。所有比例都按“视觉页面”计算：
  // cx：印章中心距页面左侧的比例；fromBottom：印章中心距页面底部的比例；
  // size：印章视觉宽度占页面视觉宽度的比例；高度按上传印章的原始宽高比自动计算，不会拉伸变形。
  // 校准依据：C:\Users\usp\Desktop\pdf 下的样例 PDF 与用户提供的红框截图。
  var presets = {
    customsLandscape: {
      name: '货物报关单（横版）',
      cx: 0.46,
      fromBottom: 0.18,
      size: 0.20,
      rotation: 0,
      opacity: 1
    },
    customsPortrait: {
      name: '货物报关单（竖版）',
      cx: 0.75,
      fromBottom: 0.15,
      size: 0.27,
      rotation: 0,
      opacity: 1
    },
    noticePortrait: {
      name: '口岸检查通知（竖版）',
      cx: 0.75,
      fromBottom: 0.13,
      size: 0.27,
      rotation: 0,
      opacity: 1
    }
  };

  var docTypes = {
    customs: { label: '货物报关单' },
    notice: { label: '口岸检查通知' }
  };

  global.PDFSEAL_PRESETS = {
    layouts: presets,
    docTypes: docTypes
  };
})(window);
