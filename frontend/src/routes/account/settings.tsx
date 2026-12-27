import { createFileRoute } from '@tanstack/react-router'
import { useState } from 'react'

import { Avatar } from '#/components/Avatar.tsx'
import { AvatarCropModal } from '#/components/AvatarCropModal.tsx'
import { useCurrentAccount } from '#/hooks/useCurrentAccount.ts'
import ProfileBasicInfoForm from '#/routes/account/-ProfileBasicInfoForm.tsx'

export const Route = createFileRoute('/account/settings')({
  component: AccountSettings,
})

function AccountSettings() {
  const { account, loading, error, refresh } = useCurrentAccount()
  const [cropModalOpen, setCropModalOpen] = useState(false)

  if (loading) {
    return <p>Loading account...</p>
  } else if (error || account == undefined) {
    return <p>Error!</p>
  }

  return (
    <div>
      <div className={'grid grid-cols-2 gap-8'}>
        <div>
          <h2>Profile information</h2>
          <ProfileBasicInfoForm />
        </div>
        <div>
          <Avatar
            className="w-full"
            avatarUrl={account.avatarUrl}
          />
          <button
            className="w-full mt-2"
            onClick={() => setCropModalOpen(true)}
          >
            Change avatar
          </button>
        </div>
      </div>
      <div>
        <h2>Actions</h2>
        <ul>
          <li>
            <a href="/account/change-password">Change password</a>
          </li>
          <li>
            <a href="/logout">Log out</a>
          </li>
        </ul>
      </div>

      <AvatarCropModal
        open={cropModalOpen}
        onClose={() => setCropModalOpen(false)}
        onUploaded={refresh}
      />
    </div>
  )
}
