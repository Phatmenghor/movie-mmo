import { expect, test } from "vitest";
import { renderToStaticMarkup } from "react-dom/server";
import { DataTableWithPagination } from "@/components/shared/common/data-table";

test("uses the supplied page and displays the total record count", () => {
  const html = renderToStaticMarkup(
    <DataTableWithPagination
      data={[{ title: "record-19" }]}
      columns={[{ key: "title", label: "Title" }]}
      viewable={false}
      currentPage={2}
      totalPages={2}
      pageSize={19}
      totalElements={20}
      onPageChange={() => undefined}
    />,
  );
  expect(html).toContain("record-19");
  expect(html).toContain("20");
  expect(html).not.toContain("record-18");
});
