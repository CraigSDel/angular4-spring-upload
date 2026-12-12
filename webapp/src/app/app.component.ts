import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FileApiService, FileResource } from './file-api.service';

@Component({
  selector: 'app-root',
  standalone: true,
  templateUrl: './app.component.html',
  styleUrl: './app.component.css',
})
export class AppComponent implements OnInit {
  private readonly fileApi = inject(FileApiService);

  readonly files = signal<FileResource[]>([]);
  readonly selectedFile = signal<File | undefined>(undefined);
  readonly status = signal('');
  readonly isUploading = signal(false);

  ngOnInit(): void {
    this.refreshFiles();
  }

  setFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.selectedFile.set(input.files?.[0]);
    this.status.set('');
  }

  onUpload(): void {
    const selectedFile = this.selectedFile();
    if (!selectedFile || this.isUploading()) {
      return;
    }

    this.isUploading.set(true);
    this.status.set('');
    this.fileApi.upload(selectedFile).subscribe({
      next: (uploadedFile) => {
        this.status.set(`Uploaded ${uploadedFile.name}.`);
        this.selectedFile.set(undefined);
        this.isUploading.set(false);
        this.refreshFiles();
      },
      error: (error: HttpErrorResponse) => {
        this.status.set(this.errorMessage(error));
        this.isUploading.set(false);
      },
    });
  }

  private refreshFiles(): void {
    this.fileApi.list().subscribe({
      next: (files) => this.files.set(files),
      error: () => this.status.set('Could not load the file list.'),
    });
  }

  private errorMessage(error: HttpErrorResponse): string {
    if (error.status === 413) {
      return 'The selected file exceeds the 128 KB upload limit.';
    }

    if (error.error && typeof error.error.detail === 'string') {
      return error.error.detail;
    }

    return 'Upload failed. Please try again.';
  }
}
