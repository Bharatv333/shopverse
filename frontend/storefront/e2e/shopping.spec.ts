import { expect, test } from '@playwright/test';

test.beforeEach(async ({ page }) => {
  await page.goto('/');
  await page.evaluate(() => localStorage.clear());   // every test starts with an empty cart
});

test('search, open a product, add it to the cart, and the cart survives a refresh', async ({ page }) => {
  // 1. Search from the header
  await page.getByPlaceholder('Search products...').fill('mouse');
  await page.getByPlaceholder('Search products...').press('Enter');
  await expect(page).toHaveURL(/\/products\?q=mouse/);

  // 2. Open the product from the results
  await page.getByRole('link', { name: 'Wireless Mouse' }).first().click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Wireless Mouse');

    // 3. Choose 2 and add to cart (read the price from the page instead of hard-coding it)
  const priceText = await page.locator('.info .price').innerText();   // e.g. "₹749"
  const price = Number(priceText.replace(/[^0-9.]/g, ''));            // 749
  const expectedTotal = `Total (2 items): ₹${(price * 2).toLocaleString('en-US')}`;   // "Total (2 items): ₹1,498"

  await page.getByRole('button', { name: 'More' }).click();
  await page.getByRole('button', { name: 'Add to cart' }).first().click();
  await expect(page.locator('.badge')).toHaveText('2');

  // 4. Go to the cart
  await page.getByRole('link', { name: 'View cart' }).click();
  await expect(page.locator('.cart-total')).toContainText(expectedTotal);

  // 5. Refresh: still there
  await page.reload();
  await expect(page.locator('.cart-total')).toContainText(expectedTotal);
});

test('a filter lives in the URL, so a shared link shows the same results', async ({ page }) => {
  await page.goto('/products?category=2&sort=price,desc');
  await expect(page.locator('app-product-card h3')).toHaveText(['Spring in Action', 'Clean Code']);
});