import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface FileResource {
  name: string;
  downloadUrl: string;
}

@Injectable({ providedIn: 'root' })
export class FileApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/files';

  list(): Observable<FileResource[]> {
    return this.http.get<FileResource[]>(this.apiUrl);
  }

  upload(file: File): Observable<FileResource> {
    const formData = new FormData();
    formData.append('file', file, file.name);
    return this.http.post<FileResource>(this.apiUrl, formData);
  }
}
