import { Capacitor, registerPlugin } from '@capacitor/core';

export interface PrBotNativePlugin {
  startBot(): Promise<void>;
  pauseBot(): Promise<void>;
  stopBot(): Promise<void>;
  showBrowser(options: { target: 'prsocial' | 'instagram' }): Promise<void>;
  hideBrowser(): Promise<void>;
  reloadBrowser(options: { target: 'prsocial' | 'instagram' }): Promise<void>;
  getStatus(): Promise<{
    isRunning: boolean;
    isPaused: boolean;
    step: number;
    stepTitle: string;
    statusFlow: string;
    currentBalance: number;
    gainPerHour: number;
    verifiedCount: number;
    failedCount: number;
    successRate: number;
  }>;
}

export const PrBotNative = registerPlugin<PrBotNativePlugin>('PrBot');

export const isAndroidNative = () => Capacitor.isNativePlatform();
