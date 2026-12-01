/** What a stop factor does now and what is scheduled for it: a change starts at the next midnight. */
import type { StopFactor } from './api/index.js';
import { formatDate } from './labels.js';

/** What checks do with a stop factor now, whatever is scheduled; `new`: they have not started with it. */
export type StatusNow = 'active' | 'off' | 'new';

export function statusNow({ active, schedule }: StopFactor): StatusNow {
	if (schedule?.change === 'CREATE') return 'new';
	return (schedule ? schedule.activeNow : active) ? 'active' : 'off';
}

export const statuses = {
	active: { label: 'Активен', tone: 'success' },
	off: { label: 'Отключён', tone: 'neutral' },
	new: { label: 'Ожидает', tone: 'warning' }
} as const satisfies Record<StatusNow, { label: string; tone: string }>;

/** "Отключение: 2 дек. 2026 г., 00:00", null when nothing is scheduled. */
export function scheduleText(factor: StopFactor): string | null {
	return factor.schedule
		? `${scheduledChange(factor)}: ${formatDate(factor.schedule.effectiveAt)}`
		: null;
}

/** What checks do until the scheduled change starts, null when nothing is scheduled. */
export function untilThen({ schedule }: StopFactor): string | null {
	if (!schedule) return null;
	if (schedule.change === 'CREATE') return 'До этого стоп-фактор не проверяет заявки.';
	return schedule.activeNow
		? `До этого заявки проверяет версия v${schedule.versionNow}.`
		: `До этого стоп-фактор отключён (версия v${schedule.versionNow}).`;
}

function scheduledChange({ active, schedule }: StopFactor): string {
	switch (schedule?.change) {
		case 'CREATE':
			return active ? 'Начало проверки' : 'Добавление (отключён)';
		case 'DELETE':
			return 'Удаление';
		default:
			if (active === schedule?.activeNow) return 'Изменение';
			return active ? 'Включение' : 'Отключение';
	}
}
