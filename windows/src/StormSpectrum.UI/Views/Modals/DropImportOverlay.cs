// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Layout;
using Avalonia.Media;
using Storm.AuroraFluid.Kit.Icons;
using StormSpectrum.Core.Localization;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Modals;

public class DropImportOverlay : Border
{
    public DropImportOverlay()
    {
        Background = new SolidColorBrush(Color.FromArgb(200, 10, 12, 22));
        IsHitTestVisible = false;

        var box = new Border
        {
            Width = 420,
            Padding = new Thickness(28),
            CornerRadius = new CornerRadius(18),
            Background = new SolidColorBrush(Color.FromArgb(235, 22, 26, 44)),
            BorderBrush = StormThemeBrushes.Accent,
            BorderThickness = new Thickness(2),
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center,
            Child = new StackPanel
            {
                Spacing = 10,
                HorizontalAlignment = HorizontalAlignment.Center,
                Children =
                {
                    new AuroraVectorIcon { Kind = AuroraIconKind.FolderVault, Size = 48, HorizontalAlignment = HorizontalAlignment.Center },
                    new TextBlock { Text = SpectrumLoc.T("DropOverlayTitle"), FontSize = 16, FontWeight = FontWeight.Bold, Foreground = Brushes.White, HorizontalAlignment = HorizontalAlignment.Center },
                    new TextBlock { Text = ".tap .tzx .z80 .sna .nex .trd .scl .dsk .p .o .mdv .mgt .ace .zip", FontSize = 11.5, Foreground = new SolidColorBrush(Color.Parse("#CBD5E1")), HorizontalAlignment = HorizontalAlignment.Center }
                }
            }
        };
        Child = box;
    }
}
