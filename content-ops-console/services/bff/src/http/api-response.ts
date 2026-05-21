export interface ApiResponse<T> {
  code: "OK" | "ERROR";
  data: T;
  message: string;
  requestId: string;
  timestamp: string;
}

export function ok<T>(data: T, requestId: string): ApiResponse<T> {
  return {
    code: "OK",
    data,
    message: "success",
    requestId,
    timestamp: new Date().toISOString()
  };
}

