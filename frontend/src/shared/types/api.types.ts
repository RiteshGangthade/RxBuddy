export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  error?: ErrorDetails;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ErrorDetails {
  code?: string;
  field?: string;
  rejectedValue?: unknown;
  fieldErrors?: FieldError[];
}

export interface FieldError {
  field: string;
  message: string;
  rejectedValue?: unknown;
}
