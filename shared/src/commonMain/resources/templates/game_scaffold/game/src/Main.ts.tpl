import App = tsCore.App;
import SceneManager = gameLib.SceneManager;
import JSUtils = gameLib.JSUtils;
import Player = gameLib.Player;
import UtilKit = tsCore.UtilKit;
import ConfigKit = tsCore.ConfigKit;
import UIFactory = tsCore.UIFactory;
import GRoot = fgui.GRoot;

/**
 * 游戏入口主类
 * 具体的 UI 布局加载与业务交互由嵌入的 AI 架构师依据 res/layout/export_manifest.json 自主编写与运行。
 */
class Main extends EProxy {
    constructor() {
        super();
        console.log("[UIForge] Game initializing...");
        game.GameConfig.init()
        JSUtils.autoEscapeURL = false
        // 1. 初始化场景管理器基准分辨率
        SceneManager.inst.gameWidth = {{CANVAS_WIDTH}};
        SceneManager.inst.gameHeight = {{CANVAS_HEIGHT}};

        game.DefineConfig.init()
        // @ts-ignore
        gameLib.ActivityButton = game.ActivityButton
        // 2. 初始化 FairyGUI 默认配置与字体
        fgui.UIConfig.defaultFont = Laya.Text.defaultFont = "Arial"
        fgui.UIConfig.modalLayerColor = "rgba(33,33,33,0.7)"

        Laya.ColorFilter["GRAY_MATRIX"] = [0.78, -0.05, 0.06, 0, 12.85, 0.01, 0.81, -0.02, 0, 12.85, -0.05, 0.05, 0.8, 0, 12.85, 0, 0, 0, 1, 0]

        Player.inst.urlParam = new gameLib.UrlParam({language: "", country: "ke"})
        Player.inst.uuid = UtilKit.randomChar()
        Player.inst.data = new game.GameData()

        // 3. 初始化 Laya 舞台引擎
        App.run({
            onEngine: async () => {
                GRoot.inst.displayObject.name = "fguiRoot"
            },
            onEnd: async () => {
                return this.initGame()
            },
            onFail() {
                console.error("init fail")
            }
        }, {
            laya: {}
        })

    }

    private async initGame(): Promise<void> {
        ConfigKit.useWebp()



    }


}

// 启动游戏实例
new Main();
