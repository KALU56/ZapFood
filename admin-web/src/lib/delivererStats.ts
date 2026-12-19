import type {
  DelivererMonthlyStats,
  DelivererPerformanceOrder,
} from "@/types/admin";

export function calculateDelivererMonthlyStats(
  delivererId: string,
  orders: DelivererPerformanceOrder[],
): DelivererMonthlyStats {
  const deliveries = orders.filter(
    (order) => order.delivererId === delivererId,
  );
  const ratings: number[] = [];
  let lateCount = 0;
  let noTimeRecorded = 0;

  for (const order of deliveries) {
    if (
      order.pickedUpAt === null ||
      order.arrivedAt === null ||
      order.arrivedAt <= order.pickedUpAt
    ) {
      noTimeRecorded += 1;
      continue;
    }

    const minutes = Math.ceil(
      (order.arrivedAt - order.pickedUpAt) / 60_000,
    );
    ratings.push(
      minutes <= 15
        ? 5
        : minutes <= 20
          ? 4
          : minutes <= 25
            ? 3
            : minutes <= 30
              ? 2
              : 1,
    );
    if (minutes > 30) lateCount += 1;
  }

  return {
    deliveries: deliveries.length,
    averageStars:
      ratings.length === 0
        ? null
        : ratings.reduce((sum, stars) => sum + stars, 0) / ratings.length,
    lateCount,
    noTimeRecorded,
    problemReports: deliveries.filter((order) => order.problemReported).length,
  };
}
