package dev.skiddy;

import dev.skiddy.asset.AssetManifest;
import dev.skiddy.config.ConfigService;
import dev.skiddy.config.ProfileService;
import dev.skiddy.event.EventBus;
import dev.skiddy.gui.ClickGuiScreen;
import dev.skiddy.mail.MailBox;
import dev.skiddy.mail.MailService;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.ModuleManager;
import dev.skiddy.module.impl.AdminList;
import dev.skiddy.module.impl.AimAssist;
import dev.skiddy.module.impl.AnchorMacro;
import dev.skiddy.module.impl.AnchorOptimizer;
import dev.skiddy.module.impl.AntiTrap;
import dev.skiddy.module.impl.AspectRatio;
import dev.skiddy.module.impl.AutoClicker;
import dev.skiddy.module.impl.AutoCrystal;
import dev.skiddy.module.impl.AutoDoubleHand;
import dev.skiddy.module.impl.AutoEat;
import dev.skiddy.module.impl.AutoFirework;
import dev.skiddy.module.impl.AutoHitCrystal;
import dev.skiddy.module.impl.AutoInvTotem;
import dev.skiddy.module.impl.AutoJumpReset;
import dev.skiddy.module.impl.AutoLog;
import dev.skiddy.module.impl.AutoLoot;
import dev.skiddy.module.impl.AutoMine;
import dev.skiddy.module.impl.AutoPot;
import dev.skiddy.module.impl.AutoReconnect;
import dev.skiddy.module.impl.AutoRespawn;
import dev.skiddy.module.impl.AutoSell;
import dev.skiddy.module.impl.AutoSpawnerSell;
import dev.skiddy.module.impl.AutoTool;
import dev.skiddy.module.impl.AutoTotem;
import dev.skiddy.module.impl.AutoTpa;
import dev.skiddy.module.impl.AutoWalk;
import dev.skiddy.module.impl.BackOrbs;
import dev.skiddy.module.impl.BlockESP;
import dev.skiddy.module.impl.BlockNotifier;
import dev.skiddy.module.impl.BlockOutline;
import dev.skiddy.module.impl.ChatMacro;
import dev.skiddy.module.impl.CircleESP;
import dev.skiddy.module.impl.ClickGUI;
import dev.skiddy.module.impl.CordSnapper;
import dev.skiddy.module.impl.Crosshair;
import dev.skiddy.module.impl.CrystalOptimizer;
import dev.skiddy.module.impl.DiscordPresence;
import dev.skiddy.module.impl.DoubleAnchor;
import dev.skiddy.module.impl.ElytraGlide;
import dev.skiddy.module.impl.ElytraSwap;
import dev.skiddy.module.impl.FakePay;
import dev.skiddy.module.impl.FakePlayer;
import dev.skiddy.module.impl.FakeStats;
import dev.skiddy.module.impl.FastPlace;
import dev.skiddy.module.impl.FreeLook;
import dev.skiddy.module.impl.Freecam;
import dev.skiddy.module.impl.FriendsModule;
import dev.skiddy.module.impl.Fullbright;
import dev.skiddy.module.impl.Goon;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.module.impl.Halo;
import dev.skiddy.module.impl.HitBox;
import dev.skiddy.module.impl.HitParticles;
import dev.skiddy.module.impl.HoleESP;
import dev.skiddy.module.impl.HoverTotem;
import dev.skiddy.module.impl.InventoryHUD;
import dev.skiddy.module.impl.ItemDropper;
import dev.skiddy.module.impl.JumpCircles;
import dev.skiddy.module.impl.KeyPearl;
import dev.skiddy.module.impl.KeyWindCharge;
import dev.skiddy.module.impl.LightFinder;
import dev.skiddy.module.impl.MaceBomber;
import dev.skiddy.module.impl.MaceSwap;
import dev.skiddy.module.impl.MobESP;
import dev.skiddy.module.impl.MotionTrail;
import dev.skiddy.module.impl.MusicHUD;
import dev.skiddy.module.impl.NameProtect;
import dev.skiddy.module.impl.NameTags;
import dev.skiddy.module.impl.NetheriteFinder;
import dev.skiddy.module.impl.NoHitDelay;
import dev.skiddy.module.impl.OreSim;
import dev.skiddy.module.impl.PearlTrajectory;
import dev.skiddy.module.impl.PlayerESP;
import dev.skiddy.module.impl.PotionRefill;
import dev.skiddy.module.impl.Proxy;
import dev.skiddy.module.impl.Radio;
import dev.skiddy.module.impl.RealHitBox;
import dev.skiddy.module.impl.SeedChunkFinder;
import dev.skiddy.module.impl.ShieldBreaker;
import dev.skiddy.module.impl.Shockwave;
import dev.skiddy.module.impl.SkinProtect;
import dev.skiddy.module.impl.SpawnerProtect;
import dev.skiddy.module.impl.SpearSwap;
import dev.skiddy.module.impl.Sprint;
import dev.skiddy.module.impl.StaticHitBoxes;
import dev.skiddy.module.impl.StorageESP;
import dev.skiddy.module.impl.SusChunkFinder;
import dev.skiddy.module.impl.SusChunkV2;
import dev.skiddy.module.impl.SuspiciousESP;
import dev.skiddy.module.impl.SwingSpeed;
import dev.skiddy.module.impl.TargetESP;
import dev.skiddy.module.impl.TargetHUD;
import dev.skiddy.module.impl.TotemOffhand;
import dev.skiddy.module.impl.TriggerBot;
import dev.skiddy.module.impl.TunnelBaseFinder;
import dev.skiddy.module.impl.WeatherNotifier;
import dev.skiddy.module.impl.support.AttackHolder;
import dev.skiddy.render.FullscreenQuad;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.svg.SvgIconBaker;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.setting.KeybindSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class SkiddyClient {
   public static final MatrixStack matrixStack = new MatrixStack();
   public static final MinecraftClient minecraftClient = MinecraftClient.getInstance();
   public static SkiddyClient skiddyClient;
   public static volatile String streamToken;
   public static int activeConfigId = 0;
   public ConfigService configService;
   private MailBox mailBox;
   public ModuleManager moduleManager;
   private EventBus eventBus;
   public boolean openedFromInventory;
   public ClickGuiScreen clickGuiScreen;
   public Screen previousScreen;
   public ExecutorService executor;

   public static Identifier id(String path) {
      return Identifier.of("skiddy", path);
   }

   public static void clearStreamToken() {
      streamToken = null;
   }

   public ProfileService getConfigService() {
      return this.configService;
   }

   public MailService getMailBox() {
      return this.mailBox;
   }

   public ModuleManager getModuleManager() {
      return this.moduleManager;
   }

   public EventBus getEventBus() {
      return this.eventBus;
   }

   public ClickGuiScreen getClickGuiScreen() {
      return this.clickGuiScreen;
   }

   public void initialize() {
      this.eventBus = new EventBus();
      EventBus.setInstance(this.eventBus);
      this.moduleManager = new ModuleManager();
      this.registerModule(new AimAssist());
      this.registerModule(new AnchorMacro());
      this.registerModule(new AutoCrystal());
      this.registerModule(new AutoDoubleHand());
      this.registerModule(new AutoHitCrystal());
      this.registerModule(new AutoInvTotem());
      this.registerModule(new AutoJumpReset());
      this.registerModule(new AutoPot());
      this.registerModule(new AnchorOptimizer());
      this.registerModule(new AutoTotem());
      this.registerModule(new CrystalOptimizer());
      this.registerModule(new DoubleAnchor());
      this.registerModule(new ElytraSwap());
      this.registerModule(new HitBox());
      this.registerModule(new HoverTotem());
      this.registerModule(new MaceBomber());
      this.registerModule(new MaceSwap());
      this.registerModule(new NoHitDelay());
      this.registerModule(new PotionRefill());
      this.registerModule(new ShieldBreaker());
      this.registerModule(new SpearSwap());
      this.registerModule(new StaticHitBoxes());
      this.registerModule(new TotemOffhand());
      this.registerModule(new TriggerBot());
      this.registerModule(new AutoClicker());
      this.registerModule(new AutoEat());
      this.registerModule(new AutoFirework());
      this.registerModule(new AutoLog());
      this.registerModule(new AutoLoot());
      this.registerModule(new AutoMine());
      this.registerModule(new AutoReconnect());
      this.registerModule(new AutoRespawn());
      this.registerModule(new AutoTool());
      this.registerModule(new AutoTpa());
      this.registerModule(new AutoWalk());
      this.registerModule(new CordSnapper());
      this.registerModule(new ElytraGlide());
      this.registerModule(new FakePlayer());
      this.registerModule(new FastPlace());
      this.registerModule(new Freecam());
      this.registerModule(new KeyPearl());
      this.registerModule(new KeyWindCharge());
      this.registerModule(new NameProtect());
      this.registerModule(new SkinProtect());
      this.registerModule(new Sprint());
      this.registerModule(new Goon());
      this.registerModule(new WeatherNotifier());
      this.registerModule(new AdminList());
      this.registerModule(new AntiTrap());
      this.registerModule(new AutoSell());
      this.registerModule(new AutoSpawnerSell());
      this.registerModule(new FakePay());
      this.registerModule(new FakeStats());
      this.registerModule(new ItemDropper());
      this.registerModule(new NetheriteFinder());
      this.registerModule(new SpawnerProtect());
      this.registerModule(new HoleESP());
      this.registerModule(new LightFinder());
      this.registerModule(new SusChunkFinder());
      this.registerModule(new SusChunkV2());
      this.registerModule(new SuspiciousESP());
      this.registerModule(new TunnelBaseFinder());
      this.registerModule(new SeedChunkFinder());
      this.registerModule(new AspectRatio());
      this.registerModule(new BlockESP());
      this.registerModule(new BlockNotifier());
      this.registerModule(new BlockOutline());
      this.registerModule(new Crosshair());
      this.registerModule(new FreeLook());
      this.registerModule(new Fullbright());
      this.registerModule(new HUD());
      this.registerModule(new InventoryHUD());
      this.registerModule(new JumpCircles());
      this.registerModule(new Halo());
      this.registerModule(new CircleESP());
      this.registerModule(new BackOrbs());
      this.registerModule(new TargetESP());
      this.registerModule(new HitParticles());
      this.registerModule(new Shockwave());
      this.registerModule(new MotionTrail());
      this.registerModule(new MobESP());
      this.registerModule(new NameTags());
      this.registerModule(new OreSim());
      this.registerModule(new PearlTrajectory());
      this.registerModule(new PlayerESP());
      this.registerModule(new RealHitBox());
      this.registerModule(new MusicHUD());
      this.registerModule(new StorageESP());
      this.registerModule(new SwingSpeed());
      this.registerModule(new TargetHUD());
      this.registerModule(new ClickGUI());
      this.registerModule(new ChatMacro());
      this.registerModule(new DiscordPresence());
      this.registerModule(new FriendsModule());
      this.registerModule(new Proxy());
      this.registerModule(new Radio());
      this.eventBus.register(this.moduleManager);
      this.eventBus.register(new AttackHolder());
      this.eventBus.register(new ShutdownHook());

      for (Module module : this.moduleManager.getModules()) {
         KeybindSetting bind = new KeybindSetting(96, module.getKeybind(), true);
         bind.onChanged(() -> onKeybindChanged(module, bind));
         module.addSetting(bind);
      }

      this.mailBox = new MailBox();
      this.mailBox.requestMessages();
      this.configService = new ConfigService();
      this.openedFromInventory = false;
      minecraftClient.execute(() -> this.createClickGui());
      minecraftClient.execute(() -> initRendering());
      minecraftClient.execute(() -> this.configService.loadActiveOnStartup());
      List<String> names = new ArrayList<>();

      for (ModuleCategory value : ModuleCategory.values()) {
         names.add(value.iconName);
      }

      for (String category : AssetManifest.ICON_NAMES) {
         names.add(category);
      }

      names.add("search");
      names.add("magnifying-glass");
      names.add("configs");
      names.add("friend");
      names.add("mail");
      names.add("shield");
      names.add("plus");
      names.add("minus");
      names.add("logo");
      SvgIconBaker.preload(names.toArray(new String[0]));
   }

   private void registerModule(Module module) {
      this.moduleManager.register(module);
   }

   private static void initRendering() {
      FullscreenQuad.init();
      FontManager.init();
      Renderer2D.init();
   }

   private void createClickGui() {
      ClickGUI clickGui = (ClickGUI)this.moduleManager.getModule(ClickGUI.class);
      clickGui.applyLayout();
      this.clickGuiScreen = new ClickGuiScreen();
   }

   private static void onKeybindChanged(Module module, KeybindSetting bind) {
      int keyCode = bind.getKey();
      module.setKeybind(keyCode);
   }
}
