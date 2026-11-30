export function ok(data, requestId) {
    return {
        code: "OK",
        data,
        message: "success",
        requestId,
        timestamp: new Date().toISOString()
    };
}
