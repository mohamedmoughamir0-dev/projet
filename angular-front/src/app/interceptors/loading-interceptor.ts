import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { finalize } from 'rxjs';
import { LoadingService } from '../services/loading';

export const loadingInterceptor: HttpInterceptorFn = (req, next) => {
  const loadingService = inject(LoadingService);
  // avant l'envoi de la requête : chargement en cours
  loadingService.setLoading(true);
  // une fois la réponse arrivée (ou en cas d'erreur) : fin du chargement
  return next(req).pipe(finalize(() => loadingService.setLoading(false)));
};
