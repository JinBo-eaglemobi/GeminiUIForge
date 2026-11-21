declare const tsCore: any;
declare const Laya: any;
declare const fgui: any;
declare const SceneManager: any;
declare const App: any;

/**
 * 游戏入口主类
 * 具体的 UI 布局加载与业务交互由嵌入的 AI 架构师依据 res/layout/export_manifest.json 自主编写与运行。
 */
class Main extends tsCore.EProxy {
    constructor() {
        super();
        this.initGame();
    }

    private initGame(): void {
        console.log("[GeminiUIForge] Game initializing...");
        const width = {{CANVAS_WIDTH}};
        const height = {{CANVAS_HEIGHT}};

        // 1. 初始化 Laya 舞台引擎
        if (typeof Laya !== "undefined") {
            if (typeof (Laya as any).init === "function" && !(Laya as any).stage) {
                (Laya as any).init(width, height, (Laya as any).WebGL);
            }
            if ((Laya as any).stage) {
                (Laya as any).stage.scaleMode = (Laya as any).Stage.SCALE_SHOWALL;
                (Laya as any).stage.alignH = (Laya as any).Stage.ALIGN_CENTER;
                (Laya as any).stage.alignV = (Laya as any).Stage.ALIGN_MIDDLE;
                (Laya as any).stage.screenMode = (Laya as any).Stage.SCREEN_NONE;
            }
        }

        // 2. 初始化场景管理器基准分辨率
        if (typeof SceneManager !== "undefined" && SceneManager.inst) {
            SceneManager.inst.gameWidth = width;
            SceneManager.inst.gameHeight = height;
        }

        // 3. 初始化 tsCore 扩展配置
        if (typeof tsCore !== "undefined" && (tsCore as any).DefineConfig && typeof (tsCore as any).DefineConfig.init === "function") {
            try {
                (tsCore as any).DefineConfig.init();
            } catch (e) {
                console.warn("[GeminiUIForge] DefineConfig.init warning:", e);
            }
        }

        // 4. 初始化 FairyGUI 默认配置与字体
        if (typeof fgui !== "undefined") {
            if (fgui.UIConfig) {
                fgui.UIConfig.defaultFont = "Outfit, Arial, sans-serif";
                fgui.UIConfig.modalLayerColor = "rgba(33,33,33,0.7)";
            }
            if (fgui.GComponent && !(fgui.GComponent.prototype as any).setupScrollPanel) {
                (fgui.GComponent.prototype as any).setupScrollPanel = function (overflowType?: any, scrollType?: any) {
                    if (typeof (this as any).setupOverflow === "function") {
                        (this as any).setupOverflow(overflowType || fgui.OverflowType.Visible);
                    }
                };
            }
            if (fgui.GRoot && fgui.GRoot.inst) {
                fgui.GRoot.inst.setSize(width, height);
            }
        }

        // 5. 将 FairyGUI 根容器挂载到 Laya 舞台上
        if (fgui.GRoot && fgui.GRoot.inst && fgui.GRoot.inst.displayObject) {
            Laya.stage.addChild(fgui.GRoot.inst.displayObject);
        }

        console.log(`[GeminiUIForge] Game ready. Resolution: ${width}x${height}`);
    }
}

// 启动游戏实例
if (typeof App !== "undefined" && App.run) {
    App.run(Main);
} else {
    new Main();
}
