import {
  BadgeCheck,
  CalendarDays,
  ContactRound,
  Folder,
  LayoutGrid,
  Mail,
  PanelLeft,
  UserRound,
  type LucideIcon,
} from "lucide-react";

type IconName = "overview" | "folder" | "user" | "profile" | "mail" | "badge" | "calendar";

const icons: Record<IconName, LucideIcon> = {
  overview: LayoutGrid,
  folder: Folder,
  user: UserRound,
  profile: ContactRound,
  mail: Mail,
  badge: BadgeCheck,
  calendar: CalendarDays,
};

export function Icon({ name }: { name: IconName }) {
  const Component = icons[name];
  return <Component className="ui-icon" size={20} strokeWidth={1.8} aria-hidden="true" />;
}

export function SidebarIcon() {
  return <PanelLeft size={20} strokeWidth={1.8} aria-hidden="true" />;
}
