import axios from "axios";

const http = axios.create({
  baseURL: "/",
  timeout: 8000
});

export default http;
