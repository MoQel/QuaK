// ImportSourceDto.java
export interface ImportSourceDto {
    name: string | null;
    url: string | null;
}

// ImportResponse.java
export interface ImportResponse {
    id: string;
    openUrl: string;
    expiresAt: string;
    name: string;
    fileName: string;
    source: ImportSourceDto;
}

// ClaimImportRequest.java
export type ClaimImportRequest =
    | { target: 'NEW_PROJECT'; projectName: string }
    | { target: 'EXISTING_PROJECT'; projectId: string };

// ClaimImportResponse.java
export interface ClaimImportResponse {
    projectId: string;
    fileId: string;
    fileName: string;
}
