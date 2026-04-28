const BASE_URL = "http://localhost:8080/ComputerDesign";

function request(path, method, data) {
  return new Promise((resolve, reject) => {
    wx.request({
      url: `${BASE_URL}${path}`,
      method,
      header: {
        "content-type": "application/json"
      },
      data,
      success: (response) => {
        if (response.statusCode >= 400) {
          const errorPayload = response.data || {};
          reject(new Error(errorPayload.message || `请求失败(${response.statusCode})`));
          return;
        }

        const result = response.data || {};

        // 兼容两种后端返回格式：
        // 1) 统一格式：{ success, message, data }
        // 2) 原始 JSON：{ ... }
        if (Object.prototype.hasOwnProperty.call(result, "success")) {
          if (!result.success) {
            reject(new Error(result.message || "请求失败"));
            return;
          }
          resolve(result.data);
          return;
        }

        resolve(result);
      },
      fail: (error) => {
        reject(new Error(error.errMsg || "网络请求失败"));
      }
    });
  });
}

function get(path) {
  return request(path, "GET");
}

function post(path, data) {
  return request(path, "POST", data);
}

module.exports = {
  BASE_URL,
  get,
  post
};