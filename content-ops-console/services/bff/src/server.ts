import "dotenv/config";

import { createApp } from "./app.js";
import { loadEnv } from "./config/env.js";

const config = loadEnv();
const app = createApp(config);

app.listen(config.port, () => {
  console.log(
    `ContentOps BFF listening on http://localhost:${config.port} in ${config.bffMode} mode`
  );
});

