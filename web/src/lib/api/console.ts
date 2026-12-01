/**
 * The console API, one function per endpoint of ENDPOINTS (vard's api/admin.ts). Loads pass their `fetch`;
 * form actions call the same functions through `action()` (#lib/server/actions.ts), with the
 * arguments the form sends as its input.
 */
import { api, type Fetch } from './client';
import { ENDPOINTS } from './endpoints';
import type { Metric, Product, StopFactor, StopFactorRequest } from './types';

export type FactorFilter = {
	search?: string;
	metricId?: string;
	productId?: string;
	segment?: string;
	active?: string;
};

export const factorsApi = {
	search: (filter: FactorFilter, fetch?: Fetch) =>
		api.get<StopFactor[]>(ENDPOINTS.stopFactors.all, { query: filter, fetch }),
	get: (factorId: number, fetch?: Fetch) =>
		api.get<StopFactor>(ENDPOINTS.stopFactors.one(factorId), { fetch }),
	versions: (factorId: number, fetch?: Fetch) =>
		api.get<StopFactor[]>(ENDPOINTS.stopFactors.versions(factorId), { fetch }),

	create: (factor: StopFactorRequest) =>
		api.post<StopFactor>(ENDPOINTS.stopFactors.all, { body: factor }),
	update: (factorId: number, factor: StopFactorRequest) =>
		api.put<StopFactor>(ENDPOINTS.stopFactors.one(factorId), { body: factor }),
	setStatus: (factorId: number, active: boolean, changeReason: string) =>
		api.patch<StopFactor>(ENDPOINTS.stopFactors.status(factorId), {
			query: { active, changeReason }
		}),
	remove: (factorId: number, changeReason: string) =>
		api.delete<void>(ENDPOINTS.stopFactors.one(factorId), { query: { changeReason } })
};

export const metricsApi = {
	list: (fetch?: Fetch) => api.get<Metric[]>(ENDPOINTS.metrics.all, { fetch })
};

export const productsApi = {
	list: (fetch?: Fetch) => api.get<Product[]>(ENDPOINTS.products.all, { fetch })
};
