import { defineMdastPlugin } from "satteri";

const PAGE = /^(?<name>[\w-]+)\.md(?<heading>#.*)?$/;

/**
 * Turns a link to a file next to the page into the address of its page. The pages link to files, because these links
 * also work on GitHub and in an editor.
 */
export const pageLinks = (base) =>
  defineMdastPlugin({
    name: "page-links",
    link(node, context) {
      const link = PAGE.exec(node.url)?.groups;
      if (link) {
        const path = link.name === "index" ? "" : `${link.name}/`;
        context.setProperty(
          node,
          "url",
          `${base}/${path}${link.heading ?? ""}`,
        );
      }
    },
  });
