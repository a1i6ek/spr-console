/**
 * The console API's report endpoints (ReportController): one per report, with the form's fields. The API checks them
 * again, calls SPR and answers the file, or a ProblemDetail with the message to show.
 */
import { withQuery } from '#lib/api/client.js';
import { ENDPOINTS } from '#lib/api/endpoints.js';
import type { ReportInput, ReportSlug } from '#lib/reports.js';

const MINUTE = 60_000;

export interface ReportRequest {
	path: string;
	/** The general report is built for minutes; the API waits up to 10 of them. */
	timeoutMs: number;
}

export function reportRequest(
	slug: Exclude<ReportSlug, 'hard-collection'>,
	input: ReportInput
): ReportRequest {
	switch (slug) {
		case 'file':
			return { path: ENDPOINTS.reports.file(input.scoringId!), timeoutMs: 3 * MINUTE };
		case 'archive':
			return {
				path: withQuery(ENDPOINTS.reports.files, { from: input.from, to: input.to }),
				timeoutMs: 6 * MINUTE
			};
		case 'general':
			return {
				path: withQuery(ENDPOINTS.reports.general, { month: input.month }),
				timeoutMs: 11 * MINUTE
			};
		case 'inn':
			return { path: ENDPOINTS.reports.byInn(input.inn!), timeoutMs: 6 * MINUTE };
	}
}
