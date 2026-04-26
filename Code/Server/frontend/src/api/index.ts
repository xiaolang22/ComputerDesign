import http from "./http";
import type { AlarmRecord, ApiResponse, Device } from "../types";

export async function register(username: string, password: string) {
  const res = await http.post<ApiResponse<{ userId: number; username: string }>>("/api/auth/register", {
    username,
    password
  });
  return res.data;
}

export async function login(username: string, password: string) {
  const res = await http.post<ApiResponse<{ token: string }>>("/api/auth/login", {
    username,
    password
  });
  return res.data;
}

export async function listDevices() {
  const res = await http.get<ApiResponse<Device[]>>("/api/devices");
  return res.data;
}

export async function listAlarms() {
  const res = await http.get<ApiResponse<AlarmRecord[]>>("/api/alarms");
  return res.data;
}

export async function createMockAlarm() {
  const res = await http.post<ApiResponse<AlarmRecord>>("/api/alarms/mock?userId=1");
  return res.data;
}

export async function reviewAlarm(alarmId: number, correct: boolean, comment: string) {
  const res = await http.post<ApiResponse<unknown>>(`/api/alarms/${alarmId}/review`, {
    userId: 1,
    correct,
    comment
  });
  return res.data;
}

export async function getRealtimePayload() {
  const res = await http.get<ApiResponse<Record<string, unknown>>>("/api/video/realtime");
  return res.data;
}
