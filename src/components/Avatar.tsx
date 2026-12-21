import {useState} from 'react';
import {getDisplayName, getInitials} from '../lib/format.ts';
import type {Contact} from '../shared/types.ts';

interface AvatarProps {
  contact?: Partial<Contact>;
  name?: string;
  color?: string;
  photoUrl?: string;
  size?: 'xs' | 'sm' | 'md' | 'lg' | 'xl' | 'hero';
  shape?: 'circle' | 'squircle';
  className?: string;
}

const SIZE_CLASSES: Record<NonNullable<AvatarProps['size']>, string> = {
  xs: 'h-7 w-7 text-[11px]',
  sm: 'h-9 w-9 text-xs',
  md: 'h-10 w-10 text-sm',
  lg: 'h-14 w-14 text-lg',
  xl: 'h-24 w-24 text-3xl',
  hero: 'h-32 w-32 sm:h-36 sm:w-36 text-5xl',
};

const SQUIRCLE_RADIUS: Record<NonNullable<AvatarProps['size']>, string> = {
  xs: 'rounded-[10px]',
  sm: 'rounded-[12px]',
  md: 'rounded-[14px]',
  lg: 'rounded-[20px]',
  xl: 'rounded-[32px]',
  hero: 'rounded-[44px]',
};

export function Avatar({
  contact,
  name,
  color,
  photoUrl,
  size = 'md',
  shape = 'circle',
  className = '',
}: AvatarProps) {
  const [imgFailed, setImgFailed] = useState(false);
  const src = !imgFailed ? (photoUrl ?? contact?.photoUrl ?? '') : '';
  const bg = color ?? contact?.avatarColor ?? '#0B57D0';
  const label = name ?? (contact ? getDisplayName(contact) : 'User');
  const initials = name
    ? name
        .split(/\s+/)
        .slice(0, 2)
        .map((p) => p[0] ?? '')
        .join('')
        .toUpperCase()
    : getInitials(contact ?? {});

  const radiusClass = shape === 'squircle' ? SQUIRCLE_RADIUS[size] : 'rounded-full';

  return (
    <div
      className={`relative shrink-0 overflow-hidden flex items-center justify-center font-semibold text-white select-none ${radiusClass} ${SIZE_CLASSES[size]} ${className}`}
      style={src ? undefined : {backgroundColor: bg}}
      aria-label={label}
    >
      {src ? (
        <img
          src={src}
          alt={label}
          referrerPolicy="no-referrer"
          onError={() => setImgFailed(true)}
          className="h-full w-full object-cover"
        />
      ) : (
        <span className="font-display tracking-tight">{initials || '?'}</span>
      )}
    </div>
  );
}
