import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AppComponent } from './app.component';

describe('AppComponent', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('shows a successful upload and refreshes the available file list', async () => {
    const fixture = TestBed.createComponent(AppComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();
    http.expectOne('/api/files').flush([]);

    component.selectedFile.set(new File(['hello'], 'hello.txt', { type: 'text/plain' }));
    component.onUpload();

    const upload = http.expectOne('/api/files');
    expect(upload.request.method).toBe('POST');
    expect(upload.request.body.get('file')).toBeInstanceOf(File);
    upload.flush({ name: 'hello.txt', downloadUrl: '/api/files/hello.txt' }, {
      status: 201,
      statusText: 'Created',
    });

    expect(component.status()).toBe('Uploaded hello.txt.');
    http.expectOne('/api/files').flush([
      { name: 'hello.txt', downloadUrl: '/api/files/hello.txt' },
    ]);
    expect(component.files()).toHaveLength(1);
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('a')?.getAttribute('href'))
      .toBe('/api/files/hello.txt');
  });

  it('shows a useful message when the upload exceeds the server limit', () => {
    const component = TestBed.createComponent(AppComponent).componentInstance;
    component.selectedFile.set(new File(['large'], 'large.txt'));
    component.onUpload();

    http.expectOne('/api/files').flush({}, {
      status: 413,
      statusText: 'Payload Too Large',
    });

    expect(component.status()).toBe('The selected file exceeds the 128 KB upload limit.');
  });
});
