// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia.Controls;
using StormSpectrum.Core.Localization;

namespace StormSpectrum.UI.Common;

/// <summary>
/// Unified tooltip helper configuring consistent delay and top placement across Windows UI controls.
/// </summary>
public static class StormTooltipHelper
{
    public const int DefaultShowDelayMs = 350;

    public static T SetTooltip<T>(T control, string? text, PlacementMode placement = PlacementMode.Top)
        where T : Control
    {
        if (string.IsNullOrWhiteSpace(text))
        {
            ToolTip.SetTip(control, null);
            return control;
        }

        string trimmed = text.Trim();
        ToolTip.SetTip(control, trimmed);
        ToolTip.SetShowDelay(control, DefaultShowDelayMs);
        ToolTip.SetPlacement(control, placement);
        return control;
    }

    public static T SetTooltipKey<T>(T control, string locKey, PlacementMode placement = PlacementMode.Top)
        where T : Control
    {
        if (string.IsNullOrWhiteSpace(locKey)) return control;
        string resolved = SpectrumLoc.T(locKey);
        return string.Equals(resolved, locKey, StringComparison.Ordinal)
            ? control
            : SetTooltip(control, resolved, placement);
    }

    public static T SetTooltipFromParts<T>(T control, string? title, string? description, PlacementMode placement = PlacementMode.Top)
        where T : Control
    {
        string combined = !string.IsNullOrWhiteSpace(description)
            ? (!string.IsNullOrWhiteSpace(title) ? $"{title.Trim()}: {description.Trim()}" : description.Trim())
            : (title?.Trim() ?? string.Empty);
        return SetTooltip(control, combined, placement);
    }
}
