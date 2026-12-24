import { Capacitor, registerPlugin } from '@capacitor/core';

export interface PrBotNativePlugin {
  startBot(): Promise<void>;
  stopBot(): Promise<void>;
  getStatus(): Promise<{
    isRunning: boolean;
    isPaused: boolean;
    step: number;
    stepTitle: string;
    earnings: number;
    verifiedCount: number;
    placesTaken: number;
    successRate: number;
  }>;
}

export const PrBotNative = registerPlugin<PrBotNativePlugin>('PrBot');

export const isAndroidNative = () => Capacitor.isNativePlatform();
