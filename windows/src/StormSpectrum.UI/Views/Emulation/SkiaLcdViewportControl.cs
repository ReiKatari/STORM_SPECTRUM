// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Media;
using Avalonia.Platform;
using Avalonia.Rendering.SceneGraph;
using Avalonia.Skia;
using Avalonia.Threading;
using SkiaSharp;
using StormSpectrum.Core.Engine;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Subsystems;

namespace StormSpectrum.UI.Views.Emulation;

/// <summary>
/// Hardware-accelerated Avalonia 12 + SkiaSharp 3.119.4 LCD viewport control supporting
/// real GPU SkSL shaders: Pass 0 Optical-Flow Frame Generation (60 -> 120 FPS),
/// AMD FSR 1 (12-tap EASU + 5-tap RCAS), AMD FSR 3 (32-phase Halton Temporal + YCoCg Variance Clip + RCAS),
/// and classic pixel/LCD/CRT shaders with automatic fallback to crisp SKSamplingOptions.
/// </summary>
public sealed class SkiaLcdViewportControl : Control
{
    private static bool s_rendererDetected;
    private static GRBackend? s_detectedBackend;

    public static string ActiveRendererInfo => s_rendererDetected
        ? DescribeBackend(s_detectedBackend)
        : "GPU: Auto";

    public static event Action<string>? RendererInfoDetected;

    private static readonly SKSamplingOptions s_nearestSampling = new(SKFilterMode.Nearest);
    private static readonly SKSamplingOptions s_linearSampling = new(SKFilterMode.Linear);
    private static readonly SKSamplingOptions s_catmullRomSampling = new(SKCubicResampler.CatmullRom);

    private static readonly object s_shaderLock = new();
    private static bool s_shadersInitialized;
    private static SKRuntimeEffect? s_frameGenEffect;
    private static SKRuntimeEffect? s_fsr1EasuEffect;
    private static SKRuntimeEffect? s_fsr3TemporalEffect;
    private static SKRuntimeEffect? s_rcasEffect;
    private static SKRuntimeEffect? s_sharpBilinearEffect;
    private static SKRuntimeEffect? s_lcdGridEffect;
    private static SKRuntimeEffect? s_rgbSubpixelEffect;
    private static SKRuntimeEffect? s_crtScanlinesEffect;
    private static SKRuntimeEffect? s_xbrzLiteEffect;
    private static SKRuntimeEffect? s_dotMatrixEffect;
    private static SKRuntimeEffect? s_crtLottesEffect;
    private static SKRuntimeEffect? s_pixellateEffect;
    private static SKRuntimeEffect? s_depth3dEffect;

    private readonly object _stateLock = new();
    private byte[] _prevBgra = [];
    private byte[] _currBgra = [];
    private int _srcWidth;
    private int _srcHeight;
    private long _frameSeq;
    private long _lastCountedSeq;
    private uint _haltonIndex;
    private float _fgProgress;
    private StormVideoFilter _filter = StormVideoFilter.CrtScanlines;
    private string _customShaderPath = string.Empty;
    private bool _shaderFilterLinear;
    private int _shaderScaleFactor;
    private string _cachedCustomShaderKey = string.Empty;
    private SKRuntimeEffect? _cachedCustomEffect;
    private int _fsrSharpness = 65;
    private int _fsrQualityMode;
    private bool _frameGeneration;
    private int _depth3dMode;
    private int _depth3dStrength = 50;
    private float _depthTiltX;
    private float _depthTiltY;
    private volatile bool _pendingHistoryReset;

    private nint _lastGrHandle;
    private SKImage? _fsr3History;
    private int _fsr3HistW;
    private int _fsr3HistH;

    public int SourceWidth { get { lock (_stateLock) return _srcWidth; } }
    public int SourceHeight { get { lock (_stateLock) return _srcHeight; } }

    public SkiaLcdViewportControl()
    {
        ClipToBounds = true;
    }

    public static string DescribeRenderer(GRContext? grContext) => DescribeBackend(grContext?.Backend);

    private static string DescribeBackend(GRBackend? backend)
    {
        if (backend == null)
        {
            return "GPU: Software";
        }

        string name = backend.Value switch
        {
            GRBackend.Vulkan => "Vulkan",
            GRBackend.OpenGL => "OpenGL / ANGLE",
            GRBackend.Direct3D => "Direct3D",
            GRBackend.Dawn => "Dawn WebGPU",
            GRBackend.Metal => "Metal",
            _ => backend.Value.ToString(),
        };
        return $"GPU: {name}";
    }

    public static void UpdateRendererInfo(GRContext? grContext)
    {
        GRBackend? backend = grContext?.Backend;
        bool changed = !s_rendererDetected || s_detectedBackend != backend;
        s_rendererDetected = true;
        s_detectedBackend = backend;
        if (changed)
        {
            string info = ActiveRendererInfo;
            Dispatcher.UIThread.Post(() => RendererInfoDetected?.Invoke(info));
        }
    }

    public void UpdateFromSession(
        SpectrumEmulatorSession emu,
        StormVideoFilter filter,
        int fsrSharpness,
        int fsrQualityMode,
        bool frameGeneration,
        int depth3dMode = 0,
        int depth3dStrength = 50,
        string? customShaderPath = null,
        bool shaderFilterLinear = false,
        int shaderScaleFactor = 0)
    {
        lock (_stateLock)
        {
            if (!emu.CopyFramePairBgra(ref _prevBgra, ref _currBgra, out int w, out int h, out long seq, out float progress))
            {
                return;
            }

            if (seq != _lastCountedSeq)
            {
                _lastCountedSeq = seq;
                _haltonIndex = (_haltonIndex + 1) & 31u;
            }

            _srcWidth = w;
            _srcHeight = h;
            _frameSeq = seq;
            _fgProgress = progress;
            _filter = filter;
            _customShaderPath = customShaderPath ?? string.Empty;
            _shaderFilterLinear = shaderFilterLinear;
            _shaderScaleFactor = Math.Clamp(shaderScaleFactor, 0, 4);
            _fsrSharpness = Math.Clamp(fsrSharpness, 0, 100);
            _fsrQualityMode = Math.Clamp(fsrQualityMode, 0, 5);
            _frameGeneration = frameGeneration;
            _depth3dMode = Math.Clamp(depth3dMode, 0, 3);
            _depth3dStrength = Math.Clamp(depth3dStrength, 25, 100);
            if (_depth3dMode != 1)
            {
                _depthTiltX = 0f;
                _depthTiltY = 0f;
            }
        }

        InvalidateVisual();
    }

    protected override void OnPointerMoved(PointerEventArgs e)
    {
        base.OnPointerMoved(e);
        if (Bounds.Width < 2 || Bounds.Height < 2) return;
        Point pos = e.GetPosition(this);
        float tx = Math.Clamp((float)((pos.X / Bounds.Width - 0.5) * 2.0), -1f, 1f);
        float ty = Math.Clamp((float)((pos.Y / Bounds.Height - 0.5) * 2.0), -1f, 1f);
        bool invalidate = false;
        lock (_stateLock)
        {
            if (_depth3dMode == 1)
            {
                _depthTiltX += (tx - _depthTiltX) * 0.45f;
                _depthTiltY += (ty - _depthTiltY) * 0.45f;
                invalidate = true;
            }
        }
        if (invalidate) InvalidateVisual();
    }

    protected override void OnPointerExited(PointerEventArgs e)
    {
        base.OnPointerExited(e);
        lock (_stateLock)
        {
            _depthTiltX = 0f;
            _depthTiltY = 0f;
        }
        InvalidateVisual();
    }

    public void ResetHistory()
    {
        _pendingHistoryReset = true;
    }

    private void DisposeHistoryOnRenderThread()
    {
        _fsr3History?.Dispose();
        _fsr3History = null;
        _fsr3HistW = 0;
        _fsr3HistH = 0;
    }

    protected override void OnDetachedFromVisualTree(VisualTreeAttachmentEventArgs e)
    {
        ResetHistory();
        base.OnDetachedFromVisualTree(e);
    }

    public override void Render(DrawingContext context)
    {
        var bounds = new Rect(0, 0, Bounds.Width, Bounds.Height);
        if (bounds.Width < 1 || bounds.Height < 1) return;
        context.Custom(new LcdDrawOperation(this, bounds));
    }

    private void RenderSkiaFrame(SKCanvas canvas, GRContext? gr, Rect bounds)
    {
        if (_pendingHistoryReset)
        {
            _pendingHistoryReset = false;
            DisposeHistoryOnRenderThread();
        }

        nint grHandle = gr?.Handle ?? nint.Zero;
        if (grHandle != _lastGrHandle)
        {
            DisposeHistoryOnRenderThread();
            _lastGrHandle = grHandle;
        }

        int srcW;
        int srcH;
        long frameSeq;
        uint haltonIndex;
        float fgProgress;
        StormVideoFilter filter;
        string customShaderPath;
        bool shaderFilterLinear;
        int shaderScaleFactor;
        int fsrSharpness;
        int fsrQualityMode;
        bool frameGen;
        int depth3dMode;
        float depth3dStrength;
        float depthTiltX;
        float depthTiltY;
        SKImage? currImage = null;
        SKImage? prevImage = null;

        lock (_stateLock)
        {
            srcW = _srcWidth;
            srcH = _srcHeight;
            int need = srcW * srcH * 4;
            if (srcW <= 0 || srcH <= 0 || _currBgra.Length < need)
            {
                canvas.Clear(SKColors.Black);
                return;
            }

            frameSeq = _frameSeq;
            haltonIndex = _haltonIndex;
            fgProgress = _fgProgress;
            filter = _filter;
            customShaderPath = _customShaderPath;
            shaderFilterLinear = _shaderFilterLinear;
            shaderScaleFactor = _shaderScaleFactor;
            fsrSharpness = _fsrSharpness;
            fsrQualityMode = _fsrQualityMode;
            frameGen = _frameGeneration;
            depth3dMode = _depth3dMode;
            depth3dStrength = Math.Clamp(_depth3dStrength / 100f, 0f, 1f);
            depthTiltX = _depthTiltX;
            depthTiltY = _depthTiltY;

            var srcInfo = new SKImageInfo(srcW, srcH, SKColorType.Bgra8888, SKAlphaType.Premul);
            currImage = SKImage.FromPixelCopy(srcInfo, _currBgra.AsSpan(0, need), srcW * 4);
            if (currImage == null)
            {
                canvas.Clear(SKColors.Black);
                return;
            }

            bool needPrev = gr != null && (
                (frameGen && fgProgress > 0.05f && fgProgress < 0.95f && frameSeq >= 2 && _prevBgra.Length >= need)
                || (filter == StormVideoFilter.Fsr3 && _prevBgra.Length >= need));
            if (needPrev)
            {
                prevImage = SKImage.FromPixelCopy(srcInfo, _prevBgra.AsSpan(0, need), srcW * 4);
            }
        }

        EnsureShadersCompiled();

        SKImage? fgImage = null;
        SKImage workingImage = currImage;

        try
        {
            var dstRect = SKRect.Create(0, 0, (float)bounds.Width, (float)bounds.Height);
            var totalMat = canvas.TotalMatrix;
            float scaleX = MathF.Sqrt(totalMat.ScaleX * totalMat.ScaleX + totalMat.SkewY * totalMat.SkewY);
            float scaleY = MathF.Sqrt(totalMat.SkewX * totalMat.SkewX + totalMat.ScaleY * totalMat.ScaleY);
            int outW = Math.Clamp((int)Math.Round(bounds.Width * Math.Max(1f, scaleX)), srcW, 3840);
            int outH = Math.Clamp((int)Math.Round(bounds.Height * Math.Max(1f, scaleY)), srcH, 2160);

            bool useDepthPass = depth3dMode != 0 && s_depth3dEffect != null && (gr != null || (long)outW * outH <= 960L * 640L);
            using SKSurface? depthSurface = useDepthPass ? CreateOffscreenSurface(gr, outW, outH) : null;
            if (depthSurface == null) useDepthPass = false;

            SKCanvas drawCanvas = useDepthPass ? depthSurface!.Canvas : canvas;
            SKRect drawRect = useDepthPass ? SKRect.Create(0, 0, outW, outH) : dstRect;
            if (useDepthPass)
            {
                drawCanvas.Clear(SKColors.Black);
            }

            // Software CPU Guard: never execute multi-pass offscreen CPU SKSurface FrameGen/FSR3/FSR1 at 1080p/1440p
            if (gr == null)
            {
                DisposeHistoryOnRenderThread();
                bool drawn = false;
                if ((long)outW * outH <= 960L * 640L)
                {
                    if (filter is StormVideoFilter.Fsr1 or StormVideoFilter.Fsr3)
                    {
                        drawn = DrawRcasPass(drawCanvas, workingImage, srcW, srcH, drawRect, fsrSharpness, fsrQualityMode);
                    }
                    else
                    {
                        drawn = DrawSinglePassEffect(drawCanvas, gr, workingImage, srcW, srcH, drawRect, filter, shaderFilterLinear, shaderScaleFactor);
                    }
                }
                if (!drawn)
                {
                    var cpuSampling = filter switch
                    {
                        StormVideoFilter.Nearest or StormVideoFilter.CrtScanlines or StormVideoFilter.RgbSubpixel => s_nearestSampling,
                        StormVideoFilter.Bilinear => s_linearSampling,
                        _ => s_catmullRomSampling,
                    };
                    drawCanvas.DrawImage(workingImage, drawRect, cpuSampling, null);
                }
                if (useDepthPass)
                {
                    using var depthInput = depthSurface!.Snapshot();
                    if (depthInput != null && DrawDepth3dPass(canvas, depthInput, outW, outH, dstRect, depth3dMode, depth3dStrength, depthTiltX, depthTiltY))
                    {
                        return;
                    }
                    if (depthInput != null)
                    {
                        canvas.DrawImage(depthInput, dstRect, s_linearSampling, null);
                    }
                }
                return;
            }

            // Pass 0: Optional Optical-Flow Midpoint Frame Generation (60 -> 120 FPS, GPU only)
            if (frameGen && fgProgress > 0.05f && fgProgress < 0.95f && frameSeq >= 2 &&
                prevImage != null && s_frameGenEffect != null)
            {
                using var fgSurface = CreateOffscreenSurface(gr, srcW, srcH);
                if (fgSurface != null)
                {
                    using var prevShader = prevImage.ToShader(SKShaderTileMode.Clamp, SKShaderTileMode.Clamp, s_linearSampling);
                    using var currShader = currImage.ToShader(SKShaderTileMode.Clamp, SKShaderTileMode.Clamp, s_linearSampling);
                    using var uniforms = new SKRuntimeEffectUniforms(s_frameGenEffect)
                    {
                        ["uSrcSize"] = new SKPoint(srcW, srcH),
                        ["uProgress"] = fgProgress,
                    };
                    using var children = new SKRuntimeEffectChildren(s_frameGenEffect)
                    {
                        ["uPrev"] = prevShader,
                        ["uCurr"] = currShader,
                    };
                    using var effectShader = s_frameGenEffect.ToShader(uniforms, children);
                    if (effectShader != null)
                    {
                        using var paint = new SKPaint { Shader = effectShader };
                        fgSurface.Canvas.Clear(SKColors.Black);
                        fgSurface.Canvas.DrawRect(SKRect.Create(0, 0, srcW, srcH), paint);
                        fgImage = fgSurface.Snapshot();
                        if (fgImage != null)
                        {
                            workingImage = fgImage;
                        }
                    }
                }
            }

            SKRuntimeEffect? customEffect = null;
            StormVideoFilter effectiveFilter = filter;
            if (!string.IsNullOrWhiteSpace(customShaderPath))
            {
                customEffect = ResolveCustomShaderEffect(customShaderPath, out effectiveFilter);
            }

            bool gpuDrawn = false;
            if (customEffect != null)
            {
                DisposeHistoryOnRenderThread();
                gpuDrawn = DrawCustomOrScaledPass(drawCanvas, gr, workingImage, srcW, srcH, drawRect, customEffect, shaderFilterLinear, shaderScaleFactor);
            }
            else if (effectiveFilter == StormVideoFilter.Fsr1)
            {
                gpuDrawn = RenderFsr1(drawCanvas, gr, workingImage, srcW, srcH, outW, outH, drawRect, fsrSharpness, fsrQualityMode);
            }
            else if (effectiveFilter == StormVideoFilter.Fsr3)
            {
                gpuDrawn = RenderFsr3(drawCanvas, gr, workingImage, prevImage ?? workingImage, srcW, srcH, outW, outH, drawRect, haltonIndex, fsrSharpness, fsrQualityMode);
            }
            else
            {
                DisposeHistoryOnRenderThread();
                gpuDrawn = DrawSinglePassEffect(drawCanvas, gr, workingImage, srcW, srcH, drawRect, effectiveFilter, shaderFilterLinear, shaderScaleFactor);
            }

            if (!gpuDrawn)
            {
                var fallbackSampling = shaderFilterLinear
                    ? s_linearSampling
                    : (effectiveFilter is StormVideoFilter.Nearest or StormVideoFilter.CrtScanlines or StormVideoFilter.RgbSubpixel or StormVideoFilter.DotMatrix or StormVideoFilter.Pixellate
                        ? s_nearestSampling
                        : (effectiveFilter == StormVideoFilter.Bilinear ? s_linearSampling : s_catmullRomSampling));
                drawCanvas.DrawImage(workingImage, drawRect, fallbackSampling, null);
            }

            if (useDepthPass)
            {
                using var depthInput = depthSurface!.Snapshot();
                if (depthInput != null && DrawDepth3dPass(canvas, depthInput, outW, outH, dstRect, depth3dMode, depth3dStrength, depthTiltX, depthTiltY))
                {
                    return;
                }
                if (depthInput != null)
                {
                    canvas.DrawImage(depthInput, dstRect, s_linearSampling, null);
                }
            }
        }
        finally
        {
            fgImage?.Dispose();
            prevImage?.Dispose();
            currImage.Dispose();
        }
    }

    private SKRuntimeEffect? ResolveCustomShaderEffect(string shaderPath, out StormVideoFilter fallbackFilter)
    {
        fallbackFilter = RetroArchShaderService.InferFallbackFilter(shaderPath);
        try
        {
            if (!File.Exists(shaderPath)) return null;
            string key = $"{shaderPath}|{File.GetLastWriteTimeUtc(shaderPath).Ticks}";
            if (key == _cachedCustomShaderKey) return _cachedCustomEffect;

            _cachedCustomShaderKey = key;
            _cachedCustomEffect?.Dispose();
            _cachedCustomEffect = null;

            string? directSksl = RetroArchShaderService.TryExtractDirectSksl(shaderPath, out fallbackFilter);
            if (!string.IsNullOrWhiteSpace(directSksl))
            {
                _cachedCustomEffect = CompileEffect(directSksl, Path.GetFileName(shaderPath));
            }
            return _cachedCustomEffect;
        }
        catch
        {
            return null;
        }
    }

    private static bool DrawCustomOrScaledPass(
        SKCanvas canvas,
        GRContext? gr,
        SKImage workingImage,
        int srcW,
        int srcH,
        SKRect dstRect,
        SKRuntimeEffect effect,
        bool filterLinear,
        int scaleFactor)
    {
        var childSampling = filterLinear ? s_linearSampling : s_nearestSampling;
        if (scaleFactor >= 1 && scaleFactor <= 4 && gr != null)
        {
            int passW = Math.Clamp(srcW * scaleFactor, srcW, 3840);
            int passH = Math.Clamp(srcH * scaleFactor, srcH, 2160);
            using var passSurface = CreateOffscreenSurface(gr, passW, passH);
            if (passSurface != null && RenderEffectToCanvas(passSurface.Canvas, workingImage, srcW, srcH, SKRect.Create(0, 0, passW, passH), effect, childSampling))
            {
                using var scaledSnap = passSurface.Snapshot();
                if (scaledSnap != null)
                {
                    canvas.DrawImage(scaledSnap, dstRect, childSampling, null);
                    return true;
                }
            }
        }
        return RenderEffectToCanvas(canvas, workingImage, srcW, srcH, dstRect, effect, childSampling);
    }

    private static bool RenderEffectToCanvas(
        SKCanvas canvas,
        SKImage workingImage,
        int srcW,
        int srcH,
        SKRect dstRect,
        SKRuntimeEffect effect,
        SKSamplingOptions childSampling)
    {
        using var texShader = workingImage.ToShader(SKShaderTileMode.Clamp, SKShaderTileMode.Clamp, childSampling);
        using var uniforms = new SKRuntimeEffectUniforms(effect)
        {
            ["uSrcSize"] = new SKPoint(srcW, srcH),
            ["uDstSize"] = new SKPoint(dstRect.Width, dstRect.Height),
        };
        using var children = new SKRuntimeEffectChildren(effect)
        {
            ["uTex"] = texShader,
        };
        using var shader = effect.ToShader(uniforms, children);
        if (shader == null) return false;

        using var paint = new SKPaint { Shader = shader };
        canvas.DrawRect(dstRect, paint);
        return true;
    }

    internal static bool RenderStaticFilterPreview(
        SKCanvas canvas,
        GRContext? gr,
        SKImage sourceImg,
        SKRect dstRect,
        StormVideoFilter filter,
        string? customShaderPath,
        bool filterLinear,
        int scaleFactor)
    {
        EnsureShadersCompiled();
        int srcW = sourceImg.Width;
        int srcH = sourceImg.Height;
        StormVideoFilter effective = filter;

        if (!string.IsNullOrWhiteSpace(customShaderPath) && File.Exists(customShaderPath))
        {
            string? sksl = RetroArchShaderService.TryExtractDirectSksl(customShaderPath, out effective);
            if (!string.IsNullOrWhiteSpace(sksl))
            {
                using var customEffect = CompileEffect(sksl, Path.GetFileName(customShaderPath));
                if (customEffect != null)
                {
                    return DrawCustomOrScaledPass(canvas, gr, sourceImg, srcW, srcH, dstRect, customEffect, filterLinear, scaleFactor);
                }
            }
        }

        if (effective is StormVideoFilter.Fsr1 or StormVideoFilter.Fsr3)
        {
            if (DrawRcasPass(canvas, sourceImg, srcW, srcH, dstRect, 75, 1))
                return true;
        }
        else if (effective is not StormVideoFilter.Nearest and not StormVideoFilter.Bilinear)
        {
            if (DrawSinglePassEffect(canvas, gr, sourceImg, srcW, srcH, dstRect, effective, filterLinear, scaleFactor))
                return true;
        }

        var sampling = effective == StormVideoFilter.Nearest ? s_nearestSampling : s_linearSampling;
        canvas.DrawImage(sourceImg, dstRect, sampling, null);
        return true;
    }

    private static bool DrawSinglePassEffect(
        SKCanvas canvas,
        GRContext? gr,
        SKImage workingImage,
        int srcW,
        int srcH,
        SKRect dstRect,
        StormVideoFilter filter,
        bool filterLinear,
        int scaleFactor)
    {
        SKRuntimeEffect? effect = filter switch
        {
            StormVideoFilter.SharpBilinear => s_sharpBilinearEffect,
            StormVideoFilter.LcdGrid => s_lcdGridEffect,
            StormVideoFilter.RgbSubpixel => s_rgbSubpixelEffect,
            StormVideoFilter.CrtScanlines => s_crtScanlinesEffect,
            StormVideoFilter.XbrzLite => s_xbrzLiteEffect,
            StormVideoFilter.DotMatrix => s_dotMatrixEffect,
            StormVideoFilter.CrtLottes => s_crtLottesEffect,
            StormVideoFilter.Pixellate => s_pixellateEffect,
            _ => null,
        };
        if (effect == null) return false;

        bool useLinear = filterLinear || filter == StormVideoFilter.SharpBilinear;
        return DrawCustomOrScaledPass(canvas, gr, workingImage, srcW, srcH, dstRect, effect, useLinear, scaleFactor);
    }

    private bool RenderFsr1(
        SKCanvas canvas,
        GRContext? gr,
        SKImage srcImage,
        int srcW,
        int srcH,
        int outW,
        int outH,
        SKRect dstRect,
        int fsrSharpness,
        int fsrQualityMode)
    {
        DisposeHistoryOnRenderThread();
        if (s_fsr1EasuEffect == null || s_rcasEffect == null) return false;

        ComputeQualityTargetSize(srcW, srcH, outW, outH, fsrQualityMode, out int pass1W, out int pass1H);
        using var pass1Surface = CreateOffscreenSurface(gr, pass1W, pass1H);
        if (pass1Surface == null) return false;

        using var srcShader = srcImage.ToShader(SKShaderTileMode.Clamp, SKShaderTileMode.Clamp, s_nearestSampling);
        using var easuUniforms = new SKRuntimeEffectUniforms(s_fsr1EasuEffect)
        {
            ["uSrcSize"] = new SKPoint(srcW, srcH),
            ["uDstSize"] = new SKPoint(pass1W, pass1H),
        };
        using var easuChildren = new SKRuntimeEffectChildren(s_fsr1EasuEffect)
        {
            ["uTex"] = srcShader,
        };
        using var easuShader = s_fsr1EasuEffect.ToShader(easuUniforms, easuChildren);
        if (easuShader == null) return false;

        using (var easuPaint = new SKPaint { Shader = easuShader })
        {
            pass1Surface.Canvas.Clear(SKColors.Black);
            pass1Surface.Canvas.DrawRect(SKRect.Create(0, 0, pass1W, pass1H), easuPaint);
        }

        using var pass1Image = pass1Surface.Snapshot();
        if (pass1Image == null) return false;

        return DrawRcasPass(canvas, pass1Image, pass1W, pass1H, dstRect, fsrSharpness, fsrQualityMode);
    }

    private bool RenderFsr3(
        SKCanvas canvas,
        GRContext? gr,
        SKImage currImage,
        SKImage prevImage,
        int srcW,
        int srcH,
        int outW,
        int outH,
        SKRect dstRect,
        uint haltonIndex,
        int fsrSharpness,
        int fsrQualityMode)
    {
        if (s_fsr3TemporalEffect == null || s_rcasEffect == null) return false;

        ComputeQualityTargetSize(srcW, srcH, outW, outH, fsrQualityMode, out int pass1W, out int pass1H);
        using var pass1Surface = CreateOffscreenSurface(gr, pass1W, pass1H);
        if (pass1Surface == null) return false;

        bool hasHistory = _fsr3History != null && _fsr3HistW == pass1W && _fsr3HistH == pass1H;
        SKImage historySource = hasHistory ? _fsr3History! : currImage;

        float jx = (Halton((int)haltonIndex + 1, 2) - 0.5f) * 0.35f;
        float jy = (Halton((int)haltonIndex + 1, 3) - 0.5f) * 0.35f;

        using var currShader = currImage.ToShader(SKShaderTileMode.Clamp, SKShaderTileMode.Clamp, s_nearestSampling);
        using var prevShader = prevImage.ToShader(SKShaderTileMode.Clamp, SKShaderTileMode.Clamp, s_linearSampling);
        using var histShader = historySource.ToShader(SKShaderTileMode.Clamp, SKShaderTileMode.Clamp, s_linearSampling);

        using var tUniforms = new SKRuntimeEffectUniforms(s_fsr3TemporalEffect)
        {
            ["uSrcSize"] = new SKPoint(srcW, srcH),
            ["uDstSize"] = new SKPoint(pass1W, pass1H),
            ["uJitter"] = new SKPoint(jx, jy),
            ["uHasHistory"] = hasHistory ? 1.0f : 0.0f,
        };
        using var tChildren = new SKRuntimeEffectChildren(s_fsr3TemporalEffect)
        {
            ["uTex"] = currShader,
            ["uPrev"] = prevShader,
            ["uHistory"] = histShader,
        };
        using var tShader = s_fsr3TemporalEffect.ToShader(tUniforms, tChildren);
        if (tShader == null) return false;

        using (var tPaint = new SKPaint { Shader = tShader })
        {
            pass1Surface.Canvas.Clear(SKColors.Black);
            pass1Surface.Canvas.DrawRect(SKRect.Create(0, 0, pass1W, pass1H), tPaint);
        }

        var nextHistory = pass1Surface.Snapshot();
        if (nextHistory == null) return false;

        _fsr3History?.Dispose();
        _fsr3History = nextHistory;
        _fsr3HistW = pass1W;
        _fsr3HistH = pass1H;

        return DrawRcasPass(canvas, nextHistory, pass1W, pass1H, dstRect, fsrSharpness, fsrQualityMode);
    }

    private static bool DrawRcasPass(
        SKCanvas canvas,
        SKImage pass1Image,
        int pass1W,
        int pass1H,
        SKRect dstRect,
        int fsrSharpness,
        int fsrQualityMode)
    {
        if (s_rcasEffect == null) return false;

        float sharpness = Math.Clamp(fsrSharpness / 100f, 0f, 1f);
        float qualityBias = fsrQualityMode switch
        {
            1 => 0.08f,
            2 => 0.16f,
            3 => 0.24f,
            _ => 0.0f,
        };

        using var pass1Shader = pass1Image.ToShader(SKShaderTileMode.Clamp, SKShaderTileMode.Clamp, s_linearSampling);
        using var rUniforms = new SKRuntimeEffectUniforms(s_rcasEffect)
        {
            ["uSrcSize"] = new SKPoint(pass1W, pass1H),
            ["uDstSize"] = new SKPoint(dstRect.Width, dstRect.Height),
            ["uSharpness"] = sharpness,
            ["uQualityBias"] = qualityBias,
        };
        using var rChildren = new SKRuntimeEffectChildren(s_rcasEffect)
        {
            ["uTex"] = pass1Shader,
        };
        using var rShader = s_rcasEffect.ToShader(rUniforms, rChildren);
        if (rShader == null) return false;

        using var rPaint = new SKPaint { Shader = rShader };
        canvas.DrawRect(dstRect, rPaint);
        return true;
    }

    private static void ComputeQualityTargetSize(int srcW, int srcH, int outW, int outH, int fsrQualityMode, out int pass1W, out int pass1H)
    {
        float scale = fsrQualityMode switch
        {
            0 => 1.00f, // Native AA (100%)
            1 => 0.80f, // Super Quality (80%)
            2 => 0.67f, // Quality (67%)
            3 => 0.59f, // Balanced (59%)
            4 => 0.50f, // Performance (50%)
            5 => 0.33f, // Ultra Performance (33%)
            _ => 0.80f,
        };
        // Keep full output resolution when viewport is near native size; scale down smoothly at 1080p/4K
        if (outW <= srcW * 2)
        {
            pass1W = outW;
            pass1H = outH;
            return;
        }
        pass1W = Math.Clamp((int)Math.Round(outW * scale), srcW, outW);
        pass1H = Math.Clamp((int)Math.Round(outH * scale), srcH, outH);
    }

    private static SKSurface? CreateOffscreenSurface(GRContext? gr, int width, int height)
    {
        var bgraInfo = new SKImageInfo(width, height, SKColorType.Bgra8888, SKAlphaType.Premul);
        if (gr != null)
        {
            var gpuSurf = SKSurface.Create(gr, false, bgraInfo);
            if (gpuSurf != null) return gpuSurf;

            var rgbaInfo = new SKImageInfo(width, height, SKColorType.Rgba8888, SKAlphaType.Premul);
            gpuSurf = SKSurface.Create(gr, false, rgbaInfo);
            if (gpuSurf != null) return gpuSurf;
        }
        return SKSurface.Create(bgraInfo);
    }

    private static float Halton(int index, int radix)
    {
        float f = 1f;
        float r = 0f;
        int i = index;
        while (i > 0)
        {
            f /= radix;
            r += f * (i % radix);
            i /= radix;
        }
        return r;
    }

    private static void EnsureShadersCompiled()
    {
        if (s_shadersInitialized) return;
        lock (s_shaderLock)
        {
            if (s_shadersInitialized) return;
            s_frameGenEffect = CompileEffect(FrameGenSksl, "FrameGen");
            s_fsr1EasuEffect = CompileEffect(Fsr1EasuSksl, "FSR1_EASU");
            s_fsr3TemporalEffect = CompileEffect(Fsr3TemporalSksl, "FSR3_Temporal");
            s_rcasEffect = CompileEffect(RcasSksl, "FSR_RCAS");
            s_sharpBilinearEffect = CompileEffect(SharpBilinearSksl, "SharpBilinear");
            s_lcdGridEffect = CompileEffect(LcdGridSksl, "LcdGrid");
            s_rgbSubpixelEffect = CompileEffect(RgbSubpixelSksl, "RgbSubpixel");
            s_crtScanlinesEffect = CompileEffect(CrtScanlinesSksl, "CrtScanlines");
            s_xbrzLiteEffect = CompileEffect(XbrzLiteSksl, "XbrzLite");
            s_dotMatrixEffect = CompileEffect(DotMatrixSksl, "DotMatrix");
            s_crtLottesEffect = CompileEffect(CrtLottesSksl, "CrtLottes");
            s_pixellateEffect = CompileEffect(PixellateSksl, "Pixellate");
            s_depth3dEffect = CompileEffect(Depth3dSksl, "Depth3D");
            s_shadersInitialized = true;
        }
    }

    private static bool DrawDepth3dPass(
        SKCanvas canvas,
        SKImage inputImage,
        int srcW,
        int srcH,
        SKRect dstRect,
        int mode,
        float strength,
        float tiltX,
        float tiltY)
    {
        if (s_depth3dEffect == null) return false;

        using var texShader = inputImage.ToShader(SKShaderTileMode.Clamp, SKShaderTileMode.Clamp, s_linearSampling);
        using var uniforms = new SKRuntimeEffectUniforms(s_depth3dEffect)
        {
            ["uSrcSize"] = new SKPoint(srcW, srcH),
            ["uDstSize"] = new SKPoint(dstRect.Width, dstRect.Height),
            ["uMode"] = (float)mode,
            ["uStrength"] = strength,
            ["uTilt"] = new SKPoint(tiltX, tiltY),
        };
        using var children = new SKRuntimeEffectChildren(s_depth3dEffect)
        {
            ["uTex"] = texShader,
        };
        using var shader = s_depth3dEffect.ToShader(uniforms, children);
        if (shader == null) return false;

        using var paint = new SKPaint { Shader = shader };
        canvas.DrawRect(dstRect, paint);
        return true;
    }

    private static SKRuntimeEffect? CompileEffect(string sksl, string tag)
    {
        try
        {
            var effect = SKRuntimeEffect.CreateShader(sksl, out string errorText);
            if (effect == null && !string.IsNullOrWhiteSpace(errorText))
            {
                Console.Error.WriteLine($"[SkiaLcdViewportControl] SkSL {tag} error: {errorText}");
            }
            return effect;
        }
        catch (Exception ex)
        {
            Console.Error.WriteLine($"[SkiaLcdViewportControl] SkSL {tag} exception: {ex.Message}");
            return null;
        }
    }

    private sealed class LcdDrawOperation : ICustomDrawOperation
    {
        private readonly SkiaLcdViewportControl _owner;

        public LcdDrawOperation(SkiaLcdViewportControl owner, Rect bounds)
        {
            _owner = owner;
            Bounds = bounds;
        }

        public Rect Bounds { get; }

        public bool HitTest(Point p) => Bounds.Contains(p);

        public bool Equals(ICustomDrawOperation? other) => false;

        public void Dispose()
        {
        }

        public void Render(ImmediateDrawingContext context)
        {
            var leaseFeature = context.TryGetFeature<ISkiaSharpApiLeaseFeature>();
            if (leaseFeature == null)
            {
                context.FillRectangle(Brushes.Black, Bounds);
                return;
            }

            using var lease = leaseFeature.Lease();
            UpdateRendererInfo(lease.GrContext);
            _owner.RenderSkiaFrame(lease.SkCanvas, lease.GrContext, Bounds);
        }
    }

    // -------------------------------------------------------------------------
    // SkSL Shaders (SkiaSharp 3.119.4 - Pixel Coordinates for .eval())
    // -------------------------------------------------------------------------

    private const string FrameGenSksl = @"
uniform shader uPrev;
uniform shader uCurr;
uniform float2 uSrcSize;
uniform float uProgress;

float luma(float3 c) {
    return dot(c, float3(0.299, 0.587, 0.114));
}

float3 samplePrev(float2 p) {
    return float3(uPrev.eval(clamp(p, float2(0.5), uSrcSize - float2(0.5))).rgb);
}

float3 sampleCurr(float2 p) {
    return float3(uCurr.eval(clamp(p, float2(0.5), uSrcSize - float2(0.5))).rgb);
}

half4 main(float2 fragCoord) {
    // 8-tap optical flow: center + 4-neighbor luma gradients -> 1-step flow -> symmetric warp
    float3 rPrev = samplePrev(fragCoord);
    float3 rCurr = sampleCurr(fragCoord);
    float lL = luma(sampleCurr(fragCoord + float2(-1.0, 0.0)));
    float lR = luma(sampleCurr(fragCoord + float2(1.0, 0.0)));
    float lU = luma(sampleCurr(fragCoord + float2(0.0, -1.0)));
    float lD = luma(sampleCurr(fragCoord + float2(0.0, 1.0)));

    float Ix = 0.5 * (lR - lL);
    float Iy = 0.5 * (lD - lU);
    float It = luma(rCurr) - luma(rPrev);
    float denom = Ix * Ix + Iy * Iy + 0.02;
    float2 flow = -(It / denom) * float2(Ix, Iy);
    float flowLen = length(flow);
    if (flowLen > 4.0) {
        flow *= 4.0 / flowLen;
    }

    float3 wPrev = samplePrev(fragCoord - flow * uProgress);
    float3 wCurr = sampleCurr(fragCoord + flow * (1.0 - uProgress));
    float3 rawBlend = mix(rPrev, rCurr, uProgress);
    float3 warpedBlend = mix(wPrev, wCurr, uProgress);

    float warpErr = length(wPrev - wCurr);
    float disocc = smoothstep(0.10, 0.36, warpErr);
    float sceneCut = smoothstep(0.28, 0.45, abs(It));
    float3 cutFrame = uProgress < 0.5 ? rPrev : rCurr;
    float3 res = mix(warpedBlend, rawBlend, disocc);
    res = mix(res, cutFrame, sceneCut);
    return half4(half3(clamp(res, 0.0, 1.0)), 1.0);
}
";

    private const string Fsr1EasuSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;

float3 tap(float2 ip) {
    float2 p = clamp(ip + float2(0.5), float2(0.5), uSrcSize - float2(0.5));
    return float3(uTex.eval(p).rgb);
}

float luma(float3 c) {
    return 0.5 * c.g + 0.25 * (c.r + c.b);
}

void easuSet(inout float2 dir, inout float len, float w, float lA, float lB, float lC, float lD, float lE) {
    float lenX = max(abs(lD - lC), abs(lC - lB));
    float dirX = lD - lB;
    dir.x += dirX * w;
    lenX = clamp(abs(dirX) / max(lenX, 0.0001), 0.0, 1.0);
    lenX *= lenX;
    len += lenX * w;

    float lenY = max(abs(lE - lC), abs(lC - lA));
    float dirY = lE - lA;
    dir.y += dirY * w;
    lenY = clamp(abs(dirY) / max(lenY, 0.0001), 0.0, 1.0);
    lenY *= lenY;
    len += lenY * w;
}

float easuTapWeight(float2 off, float2 dir, float2 scale, float lob) {
    float2 v = float2(
        off.x * dir.x + off.y * dir.y,
        off.x * (-dir.y) + off.y * dir.x
    );
    v *= scale;
    float d2 = min(dot(v, v), lob);
    float wB = 0.4 * d2 - 1.0;
    float wA = lob * d2 - 1.0;
    wB *= wB;
    wA *= wA;
    wB = (25.0 / 16.0) * wB - (25.0 / 16.0 - 1.0);
    return wB * wA;
}

half4 main(float2 fragCoord) {
    float2 pp = fragCoord * (uSrcSize / uDstSize) - float2(0.5);
    float2 fp = floor(pp);
    float2 f = pp - fp;

    // 12-tap EASU neighborhood
    float3 b = tap(fp + float2(0.0, -1.0));
    float3 c = tap(fp + float2(1.0, -1.0));
    float3 e = tap(fp + float2(-1.0, 0.0));
    float3 f0 = tap(fp + float2(0.0, 0.0));
    float3 g = tap(fp + float2(1.0, 0.0));
    float3 h = tap(fp + float2(2.0, 0.0));
    float3 i = tap(fp + float2(-1.0, 1.0));
    float3 j = tap(fp + float2(0.0, 1.0));
    float3 k = tap(fp + float2(1.0, 1.0));
    float3 l = tap(fp + float2(2.0, 1.0));
    float3 n = tap(fp + float2(0.0, 2.0));
    float3 o = tap(fp + float2(1.0, 2.0));

    float lb = luma(b); float lc = luma(c);
    float le = luma(e); float lf = luma(f0); float lg = luma(g); float lh = luma(h);
    float li = luma(i); float lj = luma(j); float lk = luma(k); float ll = luma(l);
    float ln = luma(n); float lo = luma(o);

    float2 dir = float2(0.0);
    float len = 0.0;
    easuSet(dir, len, (1.0 - f.x) * (1.0 - f.y), lb, le, lf, lg, lj);
    easuSet(dir, len, f.x * (1.0 - f.y), lc, lf, lg, lh, lk);
    easuSet(dir, len, (1.0 - f.x) * f.y, lf, li, lj, lk, ln);
    easuSet(dir, len, f.x * f.y, lg, lj, lk, ll, lo);

    float dirR = dir.x * dir.x + dir.y * dir.y;
    bool zeroDir = dirR < 0.00001;
    dir = zeroDir ? float2(1.0, 0.0) : dir * (1.0 / sqrt(dirR));

    len = len * 0.5;
    len *= len;
    float stretch = (dir.x * dir.x + dir.y * dir.y) / max(abs(dir.x), abs(dir.y));
    float2 aniso = float2(mix(1.0, stretch, len), mix(1.0, 0.5, len));
    float lob = 0.5 + ((1.0 / 4.0 - 0.04) - 0.5) * len;

    float3 sum = float3(0.0);
    float wSum = 0.0;

    float w;
    w = easuTapWeight(float2(0.0, -1.0) - f, dir, aniso, lob); sum += b * w; wSum += w;
    w = easuTapWeight(float2(1.0, -1.0) - f, dir, aniso, lob); sum += c * w; wSum += w;
    w = easuTapWeight(float2(-1.0, 0.0) - f, dir, aniso, lob); sum += e * w; wSum += w;
    w = easuTapWeight(float2(0.0, 0.0) - f, dir, aniso, lob); sum += f0 * w; wSum += w;
    w = easuTapWeight(float2(1.0, 0.0) - f, dir, aniso, lob); sum += g * w; wSum += w;
    w = easuTapWeight(float2(2.0, 0.0) - f, dir, aniso, lob); sum += h * w; wSum += w;
    w = easuTapWeight(float2(-1.0, 1.0) - f, dir, aniso, lob); sum += i * w; wSum += w;
    w = easuTapWeight(float2(0.0, 1.0) - f, dir, aniso, lob); sum += j * w; wSum += w;
    w = easuTapWeight(float2(1.0, 1.0) - f, dir, aniso, lob); sum += k * w; wSum += w;
    w = easuTapWeight(float2(2.0, 1.0) - f, dir, aniso, lob); sum += l * w; wSum += w;
    w = easuTapWeight(float2(0.0, 2.0) - f, dir, aniso, lob); sum += n * w; wSum += w;
    w = easuTapWeight(float2(1.0, 2.0) - f, dir, aniso, lob); sum += o * w; wSum += w;

    float3 min4 = min(min(f0, g), min(j, k));
    float3 max4 = max(max(f0, g), max(j, k));
    float3 res = clamp(sum / max(wSum, 0.0001), min4, max4);
    return half4(half3(res), 1.0);
}
";

    private const string Fsr3TemporalSksl = @"
uniform shader uTex;
uniform shader uPrev;
uniform shader uHistory;
uniform float2 uSrcSize;
uniform float2 uDstSize;
uniform float2 uJitter;
uniform float uHasHistory;

float luma(float3 c) {
    return dot(c, float3(0.299, 0.587, 0.114));
}

float3 rgbToYCoCg(float3 c) {
    return float3(
        0.25 * c.r + 0.50 * c.g + 0.25 * c.b,
        0.50 * c.r - 0.50 * c.b,
        -0.25 * c.r + 0.50 * c.g - 0.25 * c.b
    );
}

float3 yCoCgToRgb(float3 ycc) {
    float t = ycc.x - ycc.z;
    return clamp(float3(t + ycc.y, ycc.x + ycc.z, t - ycc.y), 0.0, 1.0);
}

float3 tapCurr(float2 ip) {
    float2 p = clamp(ip + float2(0.5), float2(0.5), uSrcSize - float2(0.5));
    return float3(uTex.eval(p).rgb);
}

float3 samplePrevLin(float2 p) {
    return float3(uPrev.eval(clamp(p, float2(0.5), uSrcSize - float2(0.5))).rgb);
}

half4 main(float2 fragCoord) {
    // 10-tap FSR 3 Temporal: 5-tap sharp bicubic + 5-tap YCoCg cross variance clipping (gamma=1.25) + 4-tap luma optical flow + 1 history sample
    float2 srcCoord = fragCoord * (uSrcSize / uDstSize);
    float2 pp = srcCoord - float2(0.5) + uJitter;
    float2 centerIp = floor(pp + float2(0.5));
    float2 d = pp - centerIp;

    float3 c = tapCurr(centerIp);
    float3 n = tapCurr(centerIp + float2(0.0, -1.0));
    float3 s = tapCurr(centerIp + float2(0.0, 1.0));
    float3 w = tapCurr(centerIp + float2(-1.0, 0.0));
    float3 e = tapCurr(centerIp + float2(1.0, 0.0));

    float3 currBic = c
        + 0.5 * (e - w) * d.x
        + 0.5 * (s - n) * d.y
        + 0.5 * (e + w - 2.0 * c) * (d.x * d.x)
        + 0.5 * (s + n - 2.0 * c) * (d.y * d.y);
    float3 mn5 = min(c, min(min(n, s), min(w, e)));
    float3 mx5 = max(c, max(max(n, s), max(w, e)));
    float3 currRgb = clamp(currBic, mn5, mx5);

    if (uHasHistory < 0.5) {
        return half4(half3(currRgb), 1.0);
    }

    float3 yC = rgbToYCoCg(c);
    float3 yN = rgbToYCoCg(n);
    float3 yS = rgbToYCoCg(s);
    float3 yW = rgbToYCoCg(w);
    float3 yE = rgbToYCoCg(e);
    float3 m1 = (yC + yN + yS + yW + yE) * 0.2;
    float3 m2 = (yC * yC + yN * yN + yS * yS + yW * yW + yE * yE) * 0.2;
    float3 sigma = sqrt(max(m2 - m1 * m1, float3(0.0)));
    float3 boxMin = m1 - 1.25 * sigma;
    float3 boxMax = m1 + 1.25 * sigma;

    float2 p = centerIp + float2(0.5);
    float lL0 = luma(samplePrevLin(p + float2(-1.0, 0.0)));
    float lR0 = luma(samplePrevLin(p + float2(1.0, 0.0)));
    float lU0 = luma(samplePrevLin(p + float2(0.0, -1.0)));
    float lD0 = luma(samplePrevLin(p + float2(0.0, 1.0)));
    float l0 = 0.25 * (lL0 + lR0 + lU0 + lD0);
    float l1 = luma(c);
    float Ix = 0.25 * ((lR0 - lL0) + (luma(e) - luma(w)));
    float Iy = 0.25 * ((lD0 - lU0) + (luma(s) - luma(n)));
    float It = l1 - l0;
    float denom = Ix * Ix + Iy * Iy + 0.025;
    float2 flowSrc = -(It / denom) * float2(Ix, Iy);
    float flowLen = length(flowSrc);
    if (flowLen > 4.0) {
        flowSrc *= 4.0 / flowLen;
    }

    float2 flowDst = flowSrc * (uDstSize / uSrcSize);
    float2 histCoord = clamp(fragCoord - flowDst, float2(0.5), uDstSize - float2(0.5));
    float3 histRgb = float3(uHistory.eval(histCoord).rgb);
    float3 histYcc = clamp(rgbToYCoCg(histRgb), boxMin, boxMax);
    float3 clippedHist = yCoCgToRgb(histYcc);

    float disocc = smoothstep(0.06, 0.28, abs(It));
    float histWeight = mix(0.84, 0.14, disocc) * uHasHistory;
    float3 res = mix(currRgb, clippedHist, histWeight);
    return half4(half3(clamp(res, 0.0, 1.0)), 1.0);
}
";

    private const string RcasSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
uniform float uSharpness;
uniform float uQualityBias;

float luma(float3 c) {
    return 0.5 * c.g + 0.25 * (c.r + c.b);
}

float3 sampleSrc(float2 p) {
    return float3(uTex.eval(clamp(p, float2(0.5), uSrcSize - float2(0.5))).rgb);
}

half4 main(float2 fragCoord) {
    float2 pos = fragCoord * (uSrcSize / uDstSize);
    float3 c = sampleSrc(pos);
    float3 n = sampleSrc(pos + float2(0.0, -1.0));
    float3 s = sampleSrc(pos + float2(0.0, 1.0));
    float3 w = sampleSrc(pos + float2(-1.0, 0.0));
    float3 e = sampleSrc(pos + float2(1.0, 0.0));

    float lC = luma(c);
    float lN = luma(n);
    float lS = luma(s);
    float lW = luma(w);
    float lE = luma(e);

    float mn = min(lC, min(min(lN, lS), min(lW, lE)));
    float mx = max(lC, max(max(lN, lS), max(lW, lE)));

    float hitMin = mn / max(4.0 * mx, 0.0001);
    float hitMax = (1.0 - mx) / max(4.0 * (1.0 - mn), 0.0001);
    float amp = min(hitMin, hitMax);

    float peak = clamp(uSharpness + uQualityBias, 0.0, 1.0);
    float lobeMax = mix(0.0, 0.1875, peak);
    float nz = 0.25 * (lN + lS + lW + lE) - lC;
    float noiseSuppress = clamp(1.0 - abs(nz) / max(mx - mn, 0.0001), 0.0, 1.0);
    float weight = -clamp(amp, 0.0, lobeMax) * peak * (0.5 + 0.5 * noiseSuppress);

    float3 res = (c + weight * (n + s + w + e)) / max(1.0 + 4.0 * weight, 0.0001);
    return half4(half3(clamp(res, 0.0, 1.0)), 1.0);
}
";

    private const string SharpBilinearSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;

half4 main(float2 fragCoord) {
    float2 scale = uDstSize / uSrcSize;
    float2 p = fragCoord / scale;
    float2 texel = floor(p);
    float2 f = p - texel;
    float2 region = 0.5 / max(scale, float2(1.0));
    float2 fSharp = clamp((f - 0.5) / max(region * 2.0, float2(0.001)) + 0.5, 0.0, 1.0);
    float2 sampleCoord = clamp(texel + fSharp, float2(0.5), uSrcSize - float2(0.5));
    return uTex.eval(sampleCoord);
}
";

    private const string LcdGridSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;

half4 main(float2 fragCoord) {
    float2 p = fragCoord * (uSrcSize / uDstSize);
    float2 f = fract(p);
    float3 col = float3(uTex.eval(clamp(floor(p) + float2(0.5), float2(0.5), uSrcSize - float2(0.5))).rgb);
    float gx = smoothstep(0.0, 0.12, f.x) * (1.0 - smoothstep(0.88, 1.0, f.x));
    float gy = smoothstep(0.0, 0.12, f.y) * (1.0 - smoothstep(0.88, 1.0, f.y));
    float grid = mix(0.76, 1.0, gx * gy);
    return half4(half3(col * grid), 1.0);
}
";

    private const string RgbSubpixelSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;

half4 main(float2 fragCoord) {
    float2 p = fragCoord * (uSrcSize / uDstSize);
    float2 f = fract(p);
    float3 col = float3(uTex.eval(clamp(floor(p) + float2(0.5), float2(0.5), uSrcSize - float2(0.5))).rgb);
    float3 sub = float3(
        smoothstep(0.0, 0.16, f.x) * (1.0 - smoothstep(0.32, 0.45, f.x)),
        smoothstep(0.28, 0.40, f.x) * (1.0 - smoothstep(0.62, 0.74, f.x)),
        smoothstep(0.58, 0.70, f.x) * (1.0 - smoothstep(0.88, 1.0, f.x))
    );
    float rowMask = mix(0.80, 1.0, smoothstep(0.0, 0.14, f.y) * (1.0 - smoothstep(0.86, 1.0, f.y)));
    float3 mask = mix(float3(0.78), float3(1.08), sub) * rowMask;
    return half4(half3(clamp(col * mask, 0.0, 1.0)), 1.0);
}
";

    private const string CrtScanlinesSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;

half4 main(float2 fragCoord) {
    float2 p = fragCoord * (uSrcSize / uDstSize);
    float3 c0 = float3(uTex.eval(clamp(p, float2(0.5), uSrcSize - float2(0.5))).rgb);
    float3 cL = float3(uTex.eval(clamp(p - float2(0.5, 0.0), float2(0.5), uSrcSize - float2(0.5))).rgb);
    float3 cR = float3(uTex.eval(clamp(p + float2(0.5, 0.0), float2(0.5), uSrcSize - float2(0.5))).rgb);
    float3 col = 0.6 * c0 + 0.2 * (cL + cR);
    float scan = 0.84 + 0.16 * sin(p.y * 6.2831853);
    float grille = 0.94 + 0.06 * sin(fragCoord.x * 2.0943951);
    return half4(half3(clamp(col * scan * grille, 0.0, 1.0)), 1.0);
}
";

    private const string XbrzLiteSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;

float3 tap(float2 ip) {
    return float3(uTex.eval(clamp(ip + float2(0.5), float2(0.5), uSrcSize - float2(0.5))).rgb);
}

half4 main(float2 fragCoord) {
    float2 p = fragCoord * (uSrcSize / uDstSize);
    float2 ip = floor(p);
    float2 f = fract(p) - float2(0.5);
    float3 c = tap(ip);
    float3 n = tap(ip + float2(0.0, -1.0));
    float3 s = tap(ip + float2(0.0, 1.0));
    float3 w = tap(ip + float2(-1.0, 0.0));
    float3 e = tap(ip + float2(1.0, 0.0));

    float3 hCol = f.x < 0.0 ? w : e;
    float3 vCol = f.y < 0.0 ? n : s;
    float dHV = length(hCol - vCol);
    float dCH = length(c - hCol);
    float dCV = length(c - vCol);

    float diag = (dHV < 0.14 && dCH > 0.08 && dCV > 0.08)
        ? clamp((abs(f.x) + abs(f.y) - 0.5) * 1.6, 0.0, 0.55)
        : 0.0;
    float3 res = mix(c, 0.5 * (hCol + vCol), diag);
    return half4(half3(clamp(res, 0.0, 1.0)), 1.0);
}
";


    private const string DotMatrixSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;

float3 dotTexel(float2 pno, float dx, float dy) {
    float2 p = clamp(floor(pno) + float2(0.5) + float2(dx, dy), float2(0.5), uSrcSize - float2(0.5));
    return float3(uTex.eval(p).rgb);
}

float dotBloom(float3 col) {
    float bright = dot(col, float3(0.30, 0.59, 0.11));
    return mix(1.0 + 0.05, 1.0 - 0.05, bright);
}

float3 dotLookup(float2 pno, float dx, float dy, float3 col) {
    float2 center = floor(pno) + float2(0.5) + float2(dx, dy);
    float2 delta = pno - center;
    float d2 = dot(delta, delta);
    float bloom = dotBloom(col);
    float w = exp(-2.4 * d2 * bloom);
    return col * w;
}

half4 main(float2 fragCoord) {
    float2 pno = fragCoord * (uSrcSize / max(uDstSize, float2(1.0)));
    float3 midCol = dotTexel(pno, 0.0, 0.0);
    float3 acc = float3(0.0);
    acc += dotLookup(pno, -1.0, -1.0, dotTexel(pno, -1.0, -1.0));
    acc += dotLookup(pno,  0.0, -1.0, dotTexel(pno,  0.0, -1.0));
    acc += dotLookup(pno,  1.0, -1.0, dotTexel(pno,  1.0, -1.0));
    acc += dotLookup(pno, -1.0,  0.0, dotTexel(pno, -1.0,  0.0));
    acc += dotLookup(pno,  0.0,  0.0, midCol);
    acc += dotLookup(pno,  1.0,  0.0, dotTexel(pno,  1.0,  0.0));
    acc += dotLookup(pno, -1.0,  1.0, dotTexel(pno, -1.0,  1.0));
    acc += dotLookup(pno,  0.0,  1.0, dotTexel(pno,  0.0,  1.0));
    acc += dotLookup(pno,  1.0,  1.0, dotTexel(pno,  1.0,  1.0));
    float3 outCol = mix(1.2 * midCol, acc, 0.65);
    return half4(half3(clamp(outCol, 0.0, 1.0)), 1.0);
}
";

    private const string CrtLottesSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;

float toLinear1(float c) {
    return (c <= 0.04045) ? c / 12.92 : pow((c + 0.055) / 1.055, 2.4);
}
float3 toLinear(float3 c) {
    return float3(toLinear1(c.r), toLinear1(c.g), toLinear1(c.b));
}
float toSrgb1(float c) {
    return (c < 0.0031308) ? c * 12.92 : 1.055 * pow(max(c, 0.0), 0.41666) - 0.055;
}
float3 toSrgb(float3 c) {
    return float3(toSrgb1(c.r), toSrgb1(c.g), toSrgb1(c.b));
}
float3 fetchTex(float2 uv, float2 off) {
    float2 p = floor(uv * uSrcSize + off) + float2(0.5);
    if (p.x < 0.0 || p.x > uSrcSize.x || p.y < 0.0 || p.y > uSrcSize.y) return float3(0.0);
    return toLinear(float3(uTex.eval(clamp(p, float2(0.5), uSrcSize - float2(0.5))).rgb));
}
float gaus(float pos, float scale) {
    return exp2(scale * pos * pos);
}
float3 horz3(float2 uv, float off, float dstX) {
    float3 b = fetchTex(uv, float2(-1.0, off));
    float3 c = fetchTex(uv, float2( 0.0, off));
    float3 d = fetchTex(uv, float2( 1.0, off));
    float wb = gaus(dstX - 1.0, -3.0);
    float wc = gaus(dstX,       -3.0);
    float wd = gaus(dstX + 1.0, -3.0);
    return (b * wb + c * wc + d * wd) / max(wb + wc + wd, 0.0001);
}
float3 horz5(float2 uv, float off, float dstX) {
    float3 a = fetchTex(uv, float2(-2.0, off));
    float3 b = fetchTex(uv, float2(-1.0, off));
    float3 c = fetchTex(uv, float2( 0.0, off));
    float3 d = fetchTex(uv, float2( 1.0, off));
    float3 e = fetchTex(uv, float2( 2.0, off));
    float wa = gaus(dstX - 2.0, -3.0);
    float wb = gaus(dstX - 1.0, -3.0);
    float wc = gaus(dstX,       -3.0);
    float wd = gaus(dstX + 1.0, -3.0);
    float we = gaus(dstX + 2.0, -3.0);
    return (a * wa + b * wb + c * wc + d * wd + e * we) / max(wa + wb + wc + wd + we, 0.0001);
}
float2 warpUv(float2 uv) {
    float2 p = uv * 2.0 - 1.0;
    p *= float2(1.0 + (p.y * p.y) * (1.0 / 32.0), 1.0 + (p.x * p.x) * (1.0 / 24.0));
    return p * 0.5 + 0.5;
}
float3 apertureMask(float x) {
    float mx = fract(x / 3.0);
    float3 mask = float3(0.55);
    if (mx < 0.333) mask.r = 1.15;
    else if (mx < 0.666) mask.g = 1.15;
    else mask.b = 1.15;
    return mask;
}
half4 main(float2 fragCoord) {
    float2 uv = warpUv(fragCoord / max(uDstSize, float2(1.0)));
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) {
        return half4(0.0, 0.0, 0.0, 1.0);
    }
    float2 pos = uv * uSrcSize;
    float2 dist = -(pos - floor(pos) - float2(0.5));
    float3 a = horz3(uv, -1.0, dist.x);
    float3 b = horz5(uv,  0.0, dist.x);
    float3 c = horz3(uv,  1.0, dist.x);
    float wa = gaus(dist.y - 1.0, -8.0);
    float wb = gaus(dist.y,       -8.0);
    float wc = gaus(dist.y + 1.0, -8.0);
    float3 col = (a * wa + b * wb + c * wc) * apertureMask(fragCoord.x) * 1.15;
    return half4(half3(clamp(toSrgb(col), 0.0, 1.0)), 1.0);
}
";

    private const string PixellateSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;

float3 sampleUv(float2 uv) {
    float2 p = clamp(uv, float2(0.0), float2(1.0)) * uSrcSize;
    return float3(uTex.eval(clamp(p, float2(0.5), uSrcSize - float2(0.5))).rgb);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uDstSize, float2(1.0));
    float2 texelSize = float2(1.0) / max(uSrcSize, float2(1.0));
    float2 range = (uSrcSize / max(uDstSize, float2(1.0))) * 0.5 * texelSize;
    float left = uv.x - range.x;
    float top = uv.y + range.y;
    float right = uv.x + range.x;
    float bottom = uv.y - range.y;

    float3 tl = sampleUv(float2(left, top));
    float3 br = sampleUv(float2(right, bottom));
    float3 bl = sampleUv(float2(left, bottom));
    float3 tr = sampleUv(float2(right, top));

    float2 border = clamp(floor(uv * uSrcSize + float2(0.5)) * texelSize, float2(left, bottom), float2(right, top));
    float totalArea = max(4.0 * range.x * range.y, 0.000001);
    float3 avg = ((border.x - left) * (top - border.y) / totalArea) * tl
               + ((right - border.x) * (border.y - bottom) / totalArea) * br
               + ((border.x - left) * (border.y - bottom) / totalArea) * bl
               + ((right - border.x) * (top - border.y) / totalArea) * tr;
    return half4(half3(clamp(avg, 0.0, 1.0)), 1.0);
}
";

    private const string Depth3dSksl = @"
uniform shader uTex;
uniform float2 uSrcSize;
uniform float2 uDstSize;
uniform float uMode;
uniform float uStrength;
uniform float2 uTilt;

float depthLuma(float3 c) {
    return dot(c, float3(0.299, 0.587, 0.114));
}

float3 sampleUv(float2 uv) {
    return float3(uTex.eval(clamp(uv, float2(0.001), float2(0.999)) * uSrcSize).rgb);
}

float estimateDepth(float2 uv) {
    float persp = mix(-0.18, 0.32, clamp(uv.y, 0.0, 1.0));
    float2 stepUv = float2(2.0) / max(uSrcSize, float2(1.0));
    float lc = depthLuma(sampleUv(uv));
    float l1 = depthLuma(sampleUv(uv + float2(stepUv.x, 0.0)));
    float l2 = depthLuma(sampleUv(uv - float2(stepUv.x, 0.0)));
    float l3 = depthLuma(sampleUv(uv + float2(0.0, stepUv.y)));
    float l4 = depthLuma(sampleUv(uv - float2(0.0, stepUv.y)));
    float lBlur = 0.25 * (l1 + l2 + l3 + l4);
    float pop = clamp((lc - lBlur) * 1.45, -0.10, 0.16);
    float margin = min(min(uv.x, 1.0 - uv.x), min(uv.y, 1.0 - uv.y));
    float edgeTaper = smoothstep(0.0, 0.06, margin);
    return clamp((persp + pop) * edgeTaper, -0.25, 0.42);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uDstSize, float2(1.0));
    float s = clamp(uStrength, 0.0, 1.0);
    if (uMode < 1.5 && uMode > 0.5) {
        float d = estimateDepth(uv);
        float2 localShift = float2(uTilt.x, uTilt.y) * (0.005 + 0.016 * s);
        float3 col = sampleUv(uv + localShift * d);
        float sheen = clamp((uTilt.x * (uv.x - 0.5) - uTilt.y * (uv.y - 0.5)) * 0.10 * s, -0.05, 0.05) * max(d, 0.0);
        float fgBoost = 1.0 + max(d, 0.0) * 0.06 * s;
        return half4(half3(clamp(col * fgBoost + float3(sheen), 0.0, 1.0)), 1.0);
    }
    if (uMode < 2.5 && uMode > 1.5) {
        float d = estimateDepth(uv);
        float shift = (0.003 + 0.011 * s) * (d - 0.06);
        float3 leftLin = pow(max(sampleUv(uv - float2(shift, 0.0)), float3(0.0)), float3(2.2));
        float3 rightLin = pow(max(sampleUv(uv + float2(shift, 0.0)), float3(0.0)), float3(2.2));
        float r = clamp(dot(leftLin, float3(0.4561, 0.50048, 0.17638)) + dot(rightLin, float3(-0.04347, -0.08794, -0.00156)), 0.0, 1.0);
        float g = clamp(dot(leftLin, float3(-0.04008, -0.03782, -0.01576)) + dot(rightLin, float3(0.37848, 0.73364, -0.01845)), 0.0, 1.0);
        float b = clamp(dot(leftLin, float3(-0.01522, -0.02059, -0.00547)) + dot(rightLin, float3(-0.07215, -0.11296, 1.2264)), 0.0, 1.0);
        return half4(half3(pow(float3(r, g, b), float3(1.0 / 2.2))), 1.0);
    }
    if (uMode > 2.5) {
        if (abs(uv.x - 0.5) < max(1.5 / max(uDstSize.x, 1.0), 0.0015)) {
            return half4(0.0, 0.0, 0.0, 1.0);
        }
        bool rightEye = uv.x >= 0.5;
        float2 sbsUv = float2(rightEye ? (uv.x - 0.5) * 2.0 : uv.x * 2.0, uv.y);
        float d = estimateDepth(sbsUv);
        float shift = (0.003 + 0.011 * s) * (d - 0.06) * (rightEye ? 1.0 : -1.0);
        float3 sbsCol = sampleUv(float2(sbsUv.x + shift, sbsUv.y));
        return half4(half3(sbsCol), 1.0);
    }
    return half4(half3(sampleUv(uv)), 1.0);
}
";
}

/// <summary>
/// Lightweight 1x1 control placed in Settings to probe the real active Skia GPU backend immediately.
/// </summary>
public sealed class SkiaRendererProbeControl : Control
{
    public SkiaRendererProbeControl()
    {
        Width = 1;
        Height = 1;
        IsHitTestVisible = false;
        Opacity = 0.01;
    }

    public override void Render(DrawingContext context)
    {
        context.Custom(new ProbeOp(new Rect(0, 0, Math.Max(1, Bounds.Width), Math.Max(1, Bounds.Height))));
    }

    private sealed class ProbeOp(Rect bounds) : ICustomDrawOperation
    {
        public Rect Bounds { get; } = bounds;
        public bool HitTest(Point p) => false;
        public bool Equals(ICustomDrawOperation? other) => false;
        public void Dispose() { }

        public void Render(ImmediateDrawingContext context)
        {
            var leaseFeature = context.TryGetFeature<ISkiaSharpApiLeaseFeature>();
            if (leaseFeature == null) return;
            using var lease = leaseFeature.Lease();
            SkiaLcdViewportControl.UpdateRendererInfo(lease.GrContext);
        }
    }
}

internal static class SpectrumShaderPreviewRenderer
{
    public static void RenderSplitPreview(
        SKCanvas canvas,
        GRContext? gr,
        SKImage sourceImg,
        SKRect dstRect,
        StormVideoFilter filter,
        string? customShaderPath,
        bool filterLinear,
        int scaleFactor,
        float splitFraction,
        SKColor accentColor)
    {
        float clampedSplit = Math.Clamp(splitFraction, 0.08f, 0.92f);
        float splitX = dstRect.Left + dstRect.Width * clampedSplit;
        var nearest = new SKSamplingOptions(SKFilterMode.Nearest);

        // BEFORE side (left of split line): crisp raw nearest pixels
        canvas.Save();
        canvas.ClipRect(SKRect.Create(dstRect.Left, dstRect.Top, splitX - dstRect.Left, dstRect.Height));
        canvas.DrawImage(sourceImg, dstRect, nearest, null);
        canvas.Restore();

        // AFTER side (right of split line): active shader / GPU effect
        canvas.Save();
        canvas.ClipRect(SKRect.Create(splitX, dstRect.Top, dstRect.Right - splitX, dstRect.Height));
        if (!SkiaLcdViewportControl.RenderStaticFilterPreview(canvas, gr, sourceImg, dstRect, filter, customShaderPath, filterLinear, scaleFactor))
        {
            var fallback = filter == StormVideoFilter.Nearest ? nearest : new SKSamplingOptions(SKFilterMode.Linear);
            canvas.DrawImage(sourceImg, dstRect, fallback, null);
        }
        canvas.Restore();

        // Split divider line and draggable center handle
        using var linePaint = new SKPaint
        {
            Color = accentColor,
            StrokeWidth = 2f,
            IsAntialias = true,
        };
        canvas.DrawLine(splitX, dstRect.Top, splitX, dstRect.Bottom, linePaint);

        float cy = dstRect.MidY;
        using var fillPaint = new SKPaint
        {
            Color = accentColor,
            IsAntialias = true,
            Style = SKPaintStyle.Fill,
        };
        canvas.DrawCircle(splitX, cy, 11f, fillPaint);

        using var glyphPaint = new SKPaint
        {
            Color = new SKColor(6, 10, 18),
            StrokeWidth = 2f,
            StrokeCap = SKStrokeCap.Round,
            IsAntialias = true,
            Style = SKPaintStyle.Stroke,
        };
        canvas.DrawLine(splitX - 3f, cy - 4f, splitX - 6f, cy, glyphPaint);
        canvas.DrawLine(splitX - 3f, cy + 4f, splitX - 6f, cy, glyphPaint);
        canvas.DrawLine(splitX + 3f, cy - 4f, splitX + 6f, cy, glyphPaint);
        canvas.DrawLine(splitX + 3f, cy + 4f, splitX + 6f, cy, glyphPaint);
    }
}

/// <summary>
/// Interactive SkiaSharp live Before/After split-slider preview canvas for SettingsView shader picker.
/// </summary>
public sealed class StormShaderPreviewControl : Control
{
    private const int SampleW = 128;
    private const int SampleH = 88;
    private readonly byte[] _pixels = new byte[SampleW * SampleH * 4];
    private DispatcherTimer? _timer;
    private float _phase;
    private float _splitFraction = 0.5f;
    private bool _dragging;

    public StormVideoFilter PreviewFilter { get; set; } = StormVideoFilter.CrtScanlines;
    public string CustomShaderPath { get; set; } = string.Empty;
    public bool ShaderFilterLinear { get; set; }
    public int ShaderScaleFactor { get; set; }
    public Color AccentColor { get; set; } = Color.Parse("#00E5FF");

    public StormShaderPreviewControl()
    {
        ClipToBounds = true;
        Cursor = new Cursor(StandardCursorType.SizeWestEast);
    }

    public void SetPreviewState(
        StormVideoFilter filter,
        string? customShaderPath,
        bool filterLinear,
        int scaleFactor,
        Color accentColor)
    {
        PreviewFilter = filter;
        CustomShaderPath = customShaderPath ?? string.Empty;
        ShaderFilterLinear = filterLinear;
        ShaderScaleFactor = scaleFactor;
        AccentColor = accentColor;
        InvalidateVisual();
    }

    protected override void OnAttachedToVisualTree(VisualTreeAttachmentEventArgs e)
    {
        base.OnAttachedToVisualTree(e);
        _timer ??= new DispatcherTimer(TimeSpan.FromMilliseconds(45), DispatcherPriority.Render, (_, _) =>
        {
            _phase += 0.14f;
            InvalidateVisual();
        });
        _timer.Start();
    }

    protected override void OnDetachedFromVisualTree(VisualTreeAttachmentEventArgs e)
    {
        _timer?.Stop();
        base.OnDetachedFromVisualTree(e);
    }

    protected override void OnPointerPressed(PointerPressedEventArgs e)
    {
        base.OnPointerPressed(e);
        _dragging = true;
        UpdateSplitFromPoint(e.GetPosition(this));
        e.Handled = true;
    }

    protected override void OnPointerMoved(PointerEventArgs e)
    {
        base.OnPointerMoved(e);
        if (_dragging)
        {
            UpdateSplitFromPoint(e.GetPosition(this));
            e.Handled = true;
        }
    }

    protected override void OnPointerReleased(PointerReleasedEventArgs e)
    {
        _dragging = false;
        base.OnPointerReleased(e);
    }

    private void UpdateSplitFromPoint(Point p)
    {
        if (Bounds.Width > 2)
        {
            _splitFraction = Math.Clamp((float)(p.X / Bounds.Width), 0.08f, 0.92f);
            InvalidateVisual();
        }
    }

    private void BuildAnimatedSpectrumSample()
    {
        int scroll = (int)(_phase * 5f);
        for (int y = 0; y < SampleH; y++)
        {
            bool stripeZone = y >= 14 && y < 34;
            bool waveZone = y >= 38 && y < 68;
            for (int x = 0; x < SampleW; x++)
            {
                byte r = 8, g = 12, b = 22;
                bool border = x < 8 || x >= SampleW - 8 || y < 8 || y >= SampleH - 8;
                if (border)
                {
                    int band = ((y + scroll / 2) / 6) & 1;
                    r = band == 0 ? (byte)0x00 : (byte)0xD7;
                    g = band == 0 ? (byte)0xD7 : (byte)0xD7;
                    b = band == 0 ? (byte)0xD7 : (byte)0x00;
                }
                else if (stripeZone)
                {
                    int diag = (x + y + scroll) / 10;
                    int paletteIdx = Math.Abs(diag) % 6;
                    switch (paletteIdx)
                    {
                        case 0: r = 0xD7; g = 0x00; b = 0x00; break;
                        case 1: r = 0xD7; g = 0xD7; b = 0x00; break;
                        case 2: r = 0x00; g = 0xD7; b = 0x00; break;
                        case 3: r = 0x00; g = 0xD7; b = 0xD7; break;
                        case 4: r = 0xD7; g = 0x00; b = 0xD7; break;
                        default: r = 0xD7; g = 0xD7; b = 0xD7; break;
                    }
                }
                else if (waveZone)
                {
                    float fy = 53f + MathF.Sin((x + _phase * 6f) * 0.16f) * 9f;
                    int sx = (x + scroll) % 24;
                    bool diamond = Math.Abs(sx - 12) + Math.Abs(y - 53) <= 5;
                    if (diamond)
                    {
                        r = 0xFF; g = 0xFF; b = 0x00;
                    }
                    else if (Math.Abs(y - fy) < 1.8f)
                    {
                        r = 0x00; g = 0xFF; b = 0xFF;
                    }
                    else if (((x / 4 + y / 4) & 1) == 0)
                    {
                        r = 16; g = 24; b = 40;
                    }
                }
                else
                {
                    bool checker = ((x / 8 + y / 8) & 1) == 0;
                    r = checker ? (byte)22 : (byte)12;
                    g = checker ? (byte)32 : (byte)18;
                    b = checker ? (byte)54 : (byte)30;
                }

                int idx = (y * SampleW + x) * 4;
                _pixels[idx] = b;
                _pixels[idx + 1] = g;
                _pixels[idx + 2] = r;
                _pixels[idx + 3] = 255;
            }
        }
    }

    public override void Render(DrawingContext context)
    {
        var bounds = new Rect(0, 0, Bounds.Width, Bounds.Height);
        if (bounds.Width < 4 || bounds.Height < 4) return;
        BuildAnimatedSpectrumSample();
        var accent = new SKColor(AccentColor.R, AccentColor.G, AccentColor.B, AccentColor.A);
        context.Custom(new PreviewDrawOp(
            bounds,
            (byte[])_pixels.Clone(),
            PreviewFilter,
            CustomShaderPath,
            ShaderFilterLinear,
            ShaderScaleFactor,
            _splitFraction,
            accent));
    }

    private sealed class PreviewDrawOp(
        Rect bounds,
        byte[] bgra,
        StormVideoFilter filter,
        string customShaderPath,
        bool filterLinear,
        int scaleFactor,
        float splitFraction,
        SKColor accentColor) : ICustomDrawOperation
    {
        public Rect Bounds { get; } = bounds;
        public bool HitTest(Point p) => Bounds.Contains(p);
        public bool Equals(ICustomDrawOperation? other) => false;
        public void Dispose() { }

        public void Render(ImmediateDrawingContext context)
        {
            var leaseFeature = context.TryGetFeature<ISkiaSharpApiLeaseFeature>();
            if (leaseFeature == null) return;
            using var lease = leaseFeature.Lease();
            var canvas = lease.SkCanvas;
            var info = new SKImageInfo(SampleW, SampleH, SKColorType.Bgra8888, SKAlphaType.Premul);
            using var img = SKImage.FromPixelCopy(info, bgra, SampleW * 4);
            if (img == null) return;
            var dstRect = SKRect.Create(0, 0, (float)Bounds.Width, (float)Bounds.Height);
            SpectrumShaderPreviewRenderer.RenderSplitPreview(
                canvas,
                lease.GrContext,
                img,
                dstRect,
                filter,
                customShaderPath,
                filterLinear,
                scaleFactor,
                splitFraction,
                accentColor);
        }
    }
}

