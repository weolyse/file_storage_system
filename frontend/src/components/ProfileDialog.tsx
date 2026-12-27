import { useEffect, useRef } from "react";
import { X } from "lucide-react";

type ProfileDialogProps = {
  user: { name: string; email: string; role: string; createdAt: string };
  initials: string;
  onClose: () => void;
};

export function ProfileDialog({ user, initials, onClose }: ProfileDialogProps) {
  const dialogRef = useRef<HTMLDialogElement>(null);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (dialog && !dialog.open) dialog.showModal();
  }, []);

  const joined = new Intl.DateTimeFormat(undefined, {
    month: "long",
    year: "numeric",
  }).format(new Date(user.createdAt));

  return (
    <dialog ref={dialogRef} className="profile-dialog" aria-labelledby="profile-heading"
      onClose={onClose}
      onClick={(event) => {
        if (event.target === event.currentTarget) event.currentTarget.close();
      }}>
      <div className="profile-dialog__content">
        <div className="profile-dialog__header">
          <div className="profile-heading">
            <span className="profile-avatar">{initials || "U"}</span>
            <div><h2 id="profile-heading">Your profile</h2><p>Account details</p></div>
          </div>
          <button className="profile-dialog__close" type="button" aria-label="Close profile"
            onClick={() => dialogRef.current?.close()}>
            <X size={20} aria-hidden="true" />
          </button>
        </div>
        <dl className="profile-list">
          <div><dt>Full name</dt><dd>{user.name}</dd></div>
          <div><dt>Email address</dt><dd>{user.email}</dd></div>
          <div><dt>Account type</dt><dd><span className="role-pill">{user.role}</span></dd></div>
          <div><dt>Member since</dt><dd>{joined}</dd></div>
        </dl>
      </div>
    </dialog>
  );
}
