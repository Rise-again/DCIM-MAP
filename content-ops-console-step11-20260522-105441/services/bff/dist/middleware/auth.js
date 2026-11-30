export const optionalDemoAuth = (_req, res, next) => {
    res.locals.authMode = "demo";
    next();
};
