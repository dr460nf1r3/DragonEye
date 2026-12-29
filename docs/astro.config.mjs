import { satteri } from "@astrojs/markdown-satteri";
import starlight from "@astrojs/starlight";
import { defineConfig, passthroughImageService } from "astro/config";
import starlightImageZoom from "starlight-image-zoom";
import starlightLinksValidator from "starlight-links-validator";
import { pageLinks } from "./plugins/page-links.mjs";
import { sidebar } from "./sidebar.mjs";

const base = "/dragoneye";
const repository = "https://github.com/dr460nf1r3/dragoneye";

export default defineConfig({
  site: "https://dr460nf1r3.github.io",
  base,
  // The reference images are small already, and this way the build needs no native image library.
  image: { service: passthroughImageService() },
  markdown: {
    processor: satteri({
      mdastPlugins: [pageLinks(base)],
      features: { smartPunctuation: false },
    }),
  },
  // The images are links to the reference images, and the name of the link decides the width in images.css.
  vite: { resolve: { preserveSymlinks: true } },
  integrations: [
    starlight({
      title: "DragonEye",
      description:
        "User guide for DragonEye, an Android client for a self-hosted Prometheus, Grafana and Alertmanager stack.",
      logo: { src: "./logo.svg", alt: "" },
      favicon: "/favicon.svg",
      social: [{ icon: "github", label: "GitHub", href: repository }],
      editLink: { baseUrl: `${repository}/edit/main/docs/` },
      customCss: ["./src/styles/colors.css", "./src/styles/images.css"],
      plugins: [starlightLinksValidator(), starlightImageZoom()],
      sidebar,
    }),
  ],
});
