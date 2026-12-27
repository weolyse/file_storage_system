import { expect, test } from "@playwright/test";

test("dashboard stays inside the viewport", async ({ page }) => {
  await page.goto("/preview.html");
  await expect(page.getByRole("heading", { name: "Files & folders" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "Your file space" })).toBeVisible();
  await expect(page.getByRole("dialog", { name: "Your profile" })).toHaveCount(0);
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth);
  expect(overflow).toBe(false);
});

test("sidebar can open and close from the visible controls", async ({ page, isMobile }) => {
  await page.goto("/preview.html");
  const topbarToggle = page.getByRole("button", { name: "Open sidebar" });
  if (isMobile) {
    await topbarToggle.click();
    await expect(page.getByRole("button", { name: "Close sidebar" })).toBeVisible();
    await page.getByRole("button", { name: "Close sidebar" }).click();
    await expect(topbarToggle).toHaveAttribute("aria-expanded", "false");
  } else {
    const toggle = page.getByRole("button", { name: "Collapse sidebar" });
    await toggle.click();
    await expect(page.getByRole("button", { name: "Expand sidebar" })).toHaveAttribute("aria-expanded", "false");
  }
  await expect(page.getByRole("heading", { name: "Overview." })).toBeVisible();
});

test("profile opens from the account menu and closes with Escape", async ({ page, isMobile }) => {
  await page.goto("/preview.html");
  if (isMobile) await page.getByRole("button", { name: "Open sidebar" }).click();
  const account = page.getByRole("button", { name: "Account menu for Alex Morgan" });
  await account.click();
  await page.getByRole("button", { name: "Your profile" }).click();
  const dialog = page.getByRole("dialog", { name: "Your profile" });
  await expect(dialog).toBeVisible();
  await expect(dialog.getByText("Alex Morgan")).toBeVisible();
  await expect(dialog.getByText("alex@example.com")).toBeVisible();
  await page.keyboard.press("Escape");
  await expect(dialog).toHaveCount(0);
  await expect(account).toBeFocused();
});

test("account menu opens and dismisses with Escape", async ({ page, isMobile }) => {
  await page.goto("/preview.html");
  if (isMobile) await page.getByRole("button", { name: "Open sidebar" }).click();
  await page.getByRole("button", { name: "Account menu for Alex Morgan" }).click();
  await expect(page.getByRole("button", { name: "Sign out" })).toBeVisible();
  await page.keyboard.press("Escape");
  await expect(page.getByRole("button", { name: "Sign out" })).toBeHidden();
});
