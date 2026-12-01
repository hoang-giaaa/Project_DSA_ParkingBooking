"""Plot median benchmark timings from the Java runner."""

import argparse
import csv
import math
from collections import defaultdict
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.ticker import FuncFormatter


TASKS = {
    "lookup": ("Tra cứu mã vé", {"linear": "Duyệt tuyến tính", "hash_map": "Hash map"}),
    "conflict": ("Kiểm tra trùng lịch", {"linear_per_bay": "Duyệt lịch theo ô", "interval_tree": "Interval tree"}),
    "best_slot": ("Chọn ô đỗ", {"linear_min": "Duyệt tìm min", "min_heap": "Min-heap"}),
    "sort": ("Sắp xếp lịch", {
        "selection_sort": "SelectionSort", "merge_sort": "MergeSort", "quick_sort": "QuickSort",
    }),
}
SIZES = (1_000, 5_000, 10_000, 50_000, 100_000)


def plot_profile(profile, title, measurements, destination):
    fig, axes = plt.subplots(2, 2, figsize=(11, 7.5), layout="constrained")
    fig.suptitle(title, fontsize=17, fontweight="bold")
    for ax, (task, (name, algorithms)) in zip(axes.flat, TASKS.items()):
        for (algorithm, label), color, marker in zip(
            algorithms.items(), ("#b75227", "#007388", "#5547a9"), ("o", "s", "^")
        ):
            series = sorted(measurements[profile, task, algorithm])
            if tuple(n for n, _ in series) != SIZES:
                raise ValueError(f"Missing or duplicate sizes for {profile}/{task}/{algorithm}")
            if any(time <= 0 for _, time in series):
                raise ValueError(f"Nonpositive timing for {profile}/{task}/{algorithm}")
            xs, ys = zip(*series)
            if any(math.isnan(time) for time in ys):
                label += " (mốc lớn chưa đo)"
            ax.plot(xs, ys, color=color, marker=marker, label=label)
        ax.set(title=name, xscale="log", yscale="log", xlabel="Số phần tử", ylabel="Trung vị (ms / thao tác)")
        ax.set_xticks(SIZES)
        ax.xaxis.set_major_formatter(FuncFormatter(lambda value, _: f"{int(value / 1000)}k"))
        ax.grid(True, which="major", alpha=0.25)
        ax.legend(loc="best", fontsize=8)
    fig.savefig(destination, dpi=160)
    plt.close(fig)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("results", type=Path)
    args = parser.parse_args()
    measurements = defaultdict(list)
    with args.results.open(encoding="utf-8", newline="") as source:
        for row in csv.DictReader(source):
            key = row["profile"], row["task"], row["algorithm"]
            timing = row["median_ms_per_operation"]
            if not timing and (row["algorithm"] != "selection_sort" or row["rounds"] != "0"):
                raise ValueError(f"Missing timing for {key}")
            measurements[key].append((int(row["n"]), float(timing) if timing else math.nan))

    for profile, title in (("off-peak", "Giờ thấp điểm"), ("peak", "Giờ cao điểm")):
        destination = args.results.with_name(f"benchmark-{profile}.png")
        plot_profile(profile, title, measurements, destination)
        print(destination)


if __name__ == "__main__":
    main()
