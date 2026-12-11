import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import type { WeeklySavedEnergy } from "../../customerMonitoring.mock";
import ChartCard from "../ChartCard/ChartCard";
import { axisTick, chartColors, formatKwh } from "../chartTheme";

type SavedEnergyChartProps = {
  months: WeeklySavedEnergy[];
};

const weeks = [
  { key: "week1", label: "Semana 1", color: chartColors.darkGreen },
  { key: "week2", label: "Semana 2", color: chartColors.orange },
  { key: "week3", label: "Semana 3", color: chartColors.green },
  { key: "week4", label: "Semana 4", color: chartColors.lime },
] as const;

const xTicks = [0, 10, 20, 30, 40, 50, 60];

function SavedEnergyChart({ months }: SavedEnergyChartProps) {
  return (
    <ChartCard
      title="Energia Economizada (kWh)"
      legend={weeks.map(({ label, color }) => ({ label, color }))}
    >
      <ResponsiveContainer width="100%" height={196}>
        <BarChart
          data={months}
          layout="vertical"
          barSize={25}
          margin={{ top: 0, right: 16, bottom: 0, left: 0 }}
          accessibilityLayer
        >
          <CartesianGrid horizontal vertical={false} stroke={chartColors.grid} />
          <XAxis
            type="number"
            domain={[0, 60]}
            ticks={xTicks}
            axisLine={false}
            tickLine={false}
            tick={axisTick}
            tickMargin={8}
          />
          <YAxis
            type="category"
            dataKey="month"
            width={40}
            axisLine={false}
            tickLine={false}
            tick={axisTick}
          />
          <Tooltip
            cursor={{ fill: chartColors.grid, opacity: 0.6 }}
            formatter={(value, name) => [`${formatKwh(Number(value))} kWh`, name]}
          />
          {weeks.map((week, index) => (
            <Bar
              key={week.key}
              dataKey={week.key}
              name={week.label}
              stackId="weeks"
              fill={week.color}
              isAnimationActive={false}
              radius={
                index === 0
                  ? [3, 0, 0, 3]
                  : index === weeks.length - 1
                    ? [0, 3, 3, 0]
                    : 0
              }
            />
          ))}
        </BarChart>
      </ResponsiveContainer>
    </ChartCard>
  );
}

export default SavedEnergyChart;
