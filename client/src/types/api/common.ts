export interface PageResponse<T> {
  content: T[];
  pageable: {
    pageNumber: number;
    pageSize: number;
    sort: {
      sorted: boolean;
      empty: boolean;
      unsorted: boolean;
    };
    offset: number;
    paged: boolean;
    unpaged: boolean;
  };
  totalElements: number;
  totalPages: number;
  last: boolean;
  size: number;
  number: number;
  numberOfElements: number;
  first: boolean;
  empty: boolean;
}

export interface ApiErrorResponse {
  success?: boolean;
  status: number;
  errorCode?: string;
  message: string;
  fieldErrors?: Record<string, string>;
  timestamp: string;
  error?: string;
  path?: string;
}

