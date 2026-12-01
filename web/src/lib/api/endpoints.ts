/**
 * Every endpoint of the console API, in one place: when a path changes in Spring, change it here.
 * Grouped as the controllers of core-console; a path with an id in it is a function of that id.
 * What each endpoint takes and answers is in console.ts.
 */

/** Where the console API is. This app's server passes every path under it on to Spring. */
export const API_BASE = '/api/v1/console';

const STOP_FACTORS = `${API_BASE}/stop-factors`;
const REPORTS = `${API_BASE}/reports`;

export const ENDPOINTS = {
	/** ConsoleAuthController */
	auth: {
		login: `${API_BASE}/auth/login`
	},

	/** StopFactorConsoleController */
	stopFactors: {
		all: STOP_FACTORS,
		one: (factorId: number) => `${STOP_FACTORS}/${factorId}`,
		versions: (factorId: number) => `${STOP_FACTORS}/${factorId}/versions`,
		status: (factorId: number) => `${STOP_FACTORS}/${factorId}/status`
	},

	/** MetricConsoleController */
	metrics: {
		all: `${API_BASE}/metrics`
	},

	/** ProductConsoleController */
	products: {
		all: `${API_BASE}/products`
	},

	/** ReportController */
	reports: {
		files: `${REPORTS}/files`,
		file: (scoringId: string) => `${REPORTS}/files/${scoringId}`,
		general: `${REPORTS}/general`,
		byInn: (inn: string) => `${REPORTS}/inn/${inn}`
	}
} as const;
