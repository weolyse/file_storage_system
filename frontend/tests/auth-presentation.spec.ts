import { expect, test } from "@playwright/test";

test("the React illustration responds to a pointer and resets", async ({ page, isMobile }) => {
  test.skip(isMobile, "Pointer hover is a desktop interaction");
  await page.goto("/login");
  await expect(page.locator(".route-transition")).toBeHidden();
  const art = page.locator(".workspace-drawing");
  await expect(art.locator(".vault-sheet")).toHaveCount(4);
  const bounds = await art.boundingBox();
  if (!bounds) throw new Error("Illustration is not visible");
  await page.mouse.move(bounds.x + bounds.width * .75, bounds.y + bounds.height * .3);
  await expect.poll(() => art.evaluate((element) => (element as SVGElement).style.getPropertyValue("--tilt-y"))).not.toBe("");
  await page.mouse.move(0, 0);
  await expect.poll(() => art.evaluate((element) => (element as SVGElement).style.getPropertyValue("--tilt-y"))).toBe("");
});

test("sign-in and registration screens display and link to each other", async ({ page }) => {
  await page.goto("/login");
  await expect(page.getByRole("heading", { name: "Sign in to Vaultline" })).toBeVisible();
  await expect(page.getByLabel("Email address")).toBeVisible();
  await expect(page.getByLabel("Password", { exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Sign in to workspace" })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);

  await page.getByRole("link", { name: "Create an account" }).click();
  await expect(page.getByRole("heading", { name: "Create an account" })).toBeVisible();
  await expect(page.getByLabel("Your name")).toBeVisible();
  await expect(page.getByLabel("Email address")).toBeVisible();
  await expect(page.getByLabel("Create a password")).toBeVisible();
  await expect(page.getByRole("button", { name: "Create your account" })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);

  await page.getByRole("link", { name: "Sign in" }).click();
  await expect(page.getByRole("heading", { name: "Sign in to Vaultline" })).toBeVisible();
});

test("access screens omit redundant labels and respect reduced motion", async ({ page }) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/login");
  await expect(page.getByText("Account access", { exact: true })).toHaveCount(0);
  await expect(page.getByText("File workspace", { exact: true })).toHaveCount(0);
  await expect(page.locator(".route-transition")).toBeHidden();
  await page.getByRole("link", { name: "Create an account" }).click();
  await expect(page.getByRole("heading", { name: "Create an account" })).toBeVisible();
  await expect(page.getByText("Account access", { exact: true })).toHaveCount(0);
  await expect(page.getByText("File workspace", { exact: true })).toHaveCount(0);
});

test("initial curtain is longer than subsequent page transitions", async ({ page }) => {
  await page.goto("/login");
  await expect(page.locator(".route-transition--initial")).toHaveCSS("animation-duration", "1.1s");
  await expect(page.locator(".route-transition")).toBeHidden();
  await page.getByRole("link", { name: "Create an account" }).click();
  await expect(page.locator(".route-transition")).toHaveCSS("animation-duration", "0.65s");
});
