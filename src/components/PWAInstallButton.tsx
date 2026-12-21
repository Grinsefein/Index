import {Download, Share, X} from 'lucide-react';
import {useState} from 'react';
import {usePWAInstall} from '../hooks/usePWAInstall.ts';

interface PWAInstallButtonProps {
  compact?: boolean;
}

export function PWAInstallButton({compact = false}: PWAInstallButtonProps) {
  const {isInstallable, isInstalled, isIOS, install} = usePWAInstall();
  const [showIOSGuide, setShowIOSGuide] = useState(false);

  if (isInstalled) return null;

  if (isInstallable) {
    return (
      <button
        type="button"
        onClick={() => void install()}
        className={`flex items-center justify-center gap-2 rounded-full bg-[#E9EEF6] text-[#0B57D0] hover:bg-[#DCE4F2] dark:bg-[#282A2C] dark:text-[#A8C7FA] dark:hover:bg-[#333537] font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
          compact ? 'h-9 px-3 text-xs' : 'w-full h-11 px-4 text-sm'
        }`}
      >
        <Download className="h-4 w-4 shrink-0" />
        <span>Install app</span>
      </button>
    );
  }

  if (isIOS) {
    return (
      <>
        <button
          type="button"
          onClick={() => setShowIOSGuide(true)}
          className={`flex items-center justify-center gap-2 rounded-full bg-[#E9EEF6] text-[#0B57D0] hover:bg-[#DCE4F2] dark:bg-[#282A2C] dark:text-[#A8C7FA] dark:hover:bg-[#333537] font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
            compact ? 'h-9 px-3 text-xs' : 'w-full h-11 px-4 text-sm'
          }`}
        >
          <Share className="h-4 w-4 shrink-0" />
          <span>Install on iOS</span>
        </button>

        {showIOSGuide && (
          <div
            className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 p-4"
            onClick={() => setShowIOSGuide(false)}
          >
            <div
              className="w-full max-w-sm rounded-3xl bg-white p-6 shadow-xl dark:bg-[#1E1F20] text-[#1F1F1F] dark:text-[#E3E3E3]"
              onClick={(e) => e.stopPropagation()}
            >
              <div className="flex items-center justify-between gap-4">
                <h3 className="text-lg font-semibold">Add Kinbook to Home Screen</h3>
                <button
                  type="button"
                  onClick={() => setShowIOSGuide(false)}
                  className="h-9 w-9 flex items-center justify-center rounded-full hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] cursor-pointer"
                  aria-label="Close"
                >
                  <X className="h-5 w-5" />
                </button>
              </div>
              <ol className="mt-4 space-y-2.5 text-sm text-[#444746] dark:text-[#C4C7C5] list-decimal list-inside">
                <li>Tap the Share icon in your Safari toolbar.</li>
                <li>Scroll down and select Add to Home Screen.</li>
                <li>Tap Add to launch Kinbook like a native app.</li>
              </ol>
              <button
                type="button"
                onClick={() => setShowIOSGuide(false)}
                className="mt-6 w-full h-11 rounded-full bg-[#0B57D0] text-white text-sm font-medium hover:bg-[#0842A0] dark:bg-[#A8C7FA] dark:text-[#062E6F] cursor-pointer"
              >
                Got it
              </button>
            </div>
          </div>
        )}
      </>
    );
  }

  return null;
}
