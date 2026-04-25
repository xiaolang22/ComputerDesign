export type ApiResponse<T> = {
  success: boolean;
  message: string;
  data: T;
};

export type Device = {
  id: number;
  name: string;
  status: string;
};

export type AlarmRecord = {
  id: number;
  alarmTime: string;
  userId: number;
  deviceName: string;
  frameNo: number;
  clipPath: string;
  leakRegion: string;
  confidence: number;
  status: string;
};
