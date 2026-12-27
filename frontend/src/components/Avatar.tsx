import { avatarSrc } from '#/lib/account.ts'

export function Avatar({
  avatarUrl,
  alt,
  className,
}: {
  avatarUrl: string | null
  alt?: string
  className?: string
}) {
  if (!avatarUrl) {
    return (
      <div
        className={`rounded-full bg-gray-200 aspect-square ${className ?? ''}`}
        aria-label={alt}
      />
    )
  }

  return (
    <img
      src={avatarSrc(avatarUrl)}
      alt={alt ?? ''}
      className={`rounded-full object-cover ${className ?? ''}`}
    />
  )
}
