import { expect, test } from '@playwright/test';

test('uploads a file, lists it, and downloads it', async ({ page }) => {
  await page.goto('/');
  await page.locator('#file').setInputFiles({
    name: 'sample.txt',
    mimeType: 'text/plain',
    buffer: Buffer.from('File upload smoke test'),
  });

  await page.getByRole('button', { name: 'Upload file' }).click();
  await expect(page.getByRole('status')).toHaveText('Uploaded sample.txt.');
  await expect(page.getByText('sample.txt', { exact: true })).toBeVisible();

  const downloadPromise = page.waitForEvent('download');
  await page.getByRole('link', { name: 'Download' }).click();
  const download = await downloadPromise;
  expect(download.suggestedFilename()).toBe('sample.txt');
});

test('reports files larger than the upload limit', async ({ page }) => {
  await page.goto('/');
  await page.locator('#file').setInputFiles({
    name: 'too-large.txt',
    mimeType: 'text/plain',
    buffer: Buffer.alloc(128 * 1024 + 1, 'x'),
  });

  await page.getByRole('button', { name: 'Upload file' }).click();
  await expect(page.getByRole('status')).toHaveText(
    'The selected file exceeds the 128 KB upload limit.',
  );
});
